package me.gabrielporto.syncboard.backend.board.service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.board.domain.BoardColumn;
import me.gabrielporto.syncboard.backend.board.dto.BoardColumnResponse;
import me.gabrielporto.syncboard.backend.board.dto.CreateBoardColumnRequest;
import me.gabrielporto.syncboard.backend.board.dto.ReorderBoardColumnsRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateBoardColumnRequest;
import me.gabrielporto.syncboard.backend.board.repository.BoardColumnRepository;
import me.gabrielporto.syncboard.backend.board.repository.CardRepository;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.project.service.ProjectPermissionService;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;
import me.gabrielporto.syncboard.backend.user.domain.User;

@Service
@RequiredArgsConstructor
public class BoardColumnService {

    private final BoardColumnRepository boardColumnRepository;
    private final CardRepository cardRepository;
    private final ProjectRepository projectRepository;
    private final CurrentUserService currentUserService;
    private final ProjectPermissionService projectPermissionService;
    private final CardPositionService cardPositionService;

    @Transactional
    public BoardColumnResponse create(UUID projectId, CreateBoardColumnRequest request) {
        var currentUser = currentUserService.getCurrentUser();
        var project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Projeto não encontrado."));

        requireCanManageColumns(projectId, currentUser);

        var name = normalizeName(request.name());
        if (boardColumnRepository.existsByProjectIdAndNameIgnoreCase(projectId, name)) {
            throw new ConflictException("Já existe uma coluna com este nome neste projeto.");
        }

        var column = new BoardColumn();
        column.setProject(project);
        column.setName(name);
        column.setPosition(nextColumnPosition(projectId));

        return BoardColumnResponse.from(boardColumnRepository.save(column));
    }

    @Transactional(readOnly = true)
    public List<BoardColumnResponse> listByProject(UUID projectId) {
        var currentUser = currentUserService.getCurrentUser();

        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }

        projectPermissionService.requireMember(projectId, currentUser);

        return boardColumnRepository.findByProjectIdOrderByPositionAsc(projectId)
                .stream()
                .map(BoardColumnResponse::from)
                .toList();
    }

    @Transactional
    public BoardColumnResponse update(UUID projectId, UUID columnId, UpdateBoardColumnRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        requireCanManageColumns(projectId, currentUser);

        var column = getColumn(projectId, columnId);
        var name = normalizeName(request.name());
        if (boardColumnRepository.existsByProjectIdAndNameIgnoreCaseAndIdNot(projectId, name, columnId)) {
            throw new ConflictException("Já existe uma coluna com este nome neste projeto.");
        }

        column.setName(name);

        return BoardColumnResponse.from(column);
    }

    @Transactional
    public List<BoardColumnResponse> reorder(UUID projectId, ReorderBoardColumnsRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }

        requireCanManageColumns(projectId, currentUser);

        var columns = boardColumnRepository.findByProjectIdOrderByPositionAsc(projectId);
        cardPositionService.validateCompleteColumnOrder(columns, request.columnIds());
        cardPositionService.reorderColumns(columns, request.columnIds());

        return columns.stream()
                .sorted(Comparator.comparing(BoardColumn::getPosition))
                .map(BoardColumnResponse::from)
                .toList();
    }

    @Transactional
    public void delete(UUID projectId, UUID columnId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        requireCanManageColumns(projectId, currentUser);

        var column = getColumn(projectId, columnId);
        if (cardRepository.existsByColumnId(columnId)) {
            throw new ConflictException("Não é possível excluir uma coluna que possui cards.");
        }

        boardColumnRepository.delete(column);

        var remainingColumns = boardColumnRepository.findByProjectIdOrderByPositionAsc(projectId)
                .stream()
                .filter(remainingColumn -> !remainingColumn.getId().equals(columnId))
                .toList();

        for (var index = 0; index < remainingColumns.size(); index++) {
            remainingColumns.get(index).setPosition(index + 1);
        }
    }

    private BoardColumn getColumn(UUID projectId, UUID columnId) {
        return boardColumnRepository.findByIdAndProjectId(columnId, projectId)
                .orElseThrow(() -> new NotFoundException("Coluna não encontrada neste projeto."));
    }

    private void ensureProjectExists(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }
    }

    private void requireCanManageColumns(UUID projectId, User user) {
        var role = projectPermissionService.requireRole(projectId, user);

        if (role != ProjectRole.OWNER && role != ProjectRole.ADMIN) {
            throw new AccessDeniedException("Você não tem permissão para gerenciar colunas neste projeto.");
        }
    }

    private Integer nextColumnPosition(UUID projectId) {
        return boardColumnRepository.findTopByProjectIdOrderByPositionDesc(projectId)
                .map(column -> column.getPosition() + 1)
                .orElse(1);
    }

    private String normalizeName(String name) {
        return name.trim();
    }
}
