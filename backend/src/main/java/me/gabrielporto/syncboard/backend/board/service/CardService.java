package me.gabrielporto.syncboard.backend.board.service;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.board.domain.BoardColumn;
import me.gabrielporto.syncboard.backend.board.domain.Card;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;
import me.gabrielporto.syncboard.backend.board.dto.CardResponse;
import me.gabrielporto.syncboard.backend.board.dto.CreateCardRequest;
import me.gabrielporto.syncboard.backend.board.dto.MoveCardRequest;
import me.gabrielporto.syncboard.backend.board.dto.ReorderCardsRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateCardRequest;
import me.gabrielporto.syncboard.backend.board.repository.BoardColumnRepository;
import me.gabrielporto.syncboard.backend.board.repository.CardRepository;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardCategoryRepository;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardPriorityRepository;
import me.gabrielporto.syncboard.backend.project.repository.ProjectMemberRepository;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.project.service.ProjectPermissionService;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;
import me.gabrielporto.syncboard.backend.user.domain.User;

@Service
@RequiredArgsConstructor
public class CardService {

    private final CardRepository cardRepository;
    private final BoardColumnRepository boardColumnRepository;
    private final ProjectCardCategoryRepository projectCardCategoryRepository;
    private final ProjectCardPriorityRepository projectCardPriorityRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final CurrentUserService currentUserService;
    private final ProjectPermissionService projectPermissionService;
    private final CardPositionService cardPositionService;

    @Transactional
    public CardResponse create(UUID projectId, UUID columnId, CreateCardRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        var column = getColumn(projectId, columnId);
        var card = new Card();
        card.setProject(column.getProject());
        card.setColumn(column);
        card.setTitle(request.title().trim());
        card.setDescription(normalizeDescription(request.description()));
        card.setAssignee(findAssignee(projectId, request.assigneeId()));
        card.setCategory(findCategory(projectId, request.categoryId()));
        card.setPriority(findPriorityOrDefault(projectId, request.priorityId()));
        card.setDueDate(request.dueDate());
        card.setPosition(nextCardPosition(columnId));
        card.setCreatedBy(currentUser);

        return CardResponse.from(cardRepository.save(card));
    }

    @Transactional(readOnly = true)
    public List<CardResponse> listByProject(UUID projectId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        return cardRepository.findByProjectIdOrdered(projectId)
                .stream()
                .map(CardResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CardResponse> listByColumn(UUID projectId, UUID columnId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        getColumn(projectId, columnId);

        return cardRepository.findByColumnIdOrderByPositionAsc(columnId)
                .stream()
                .map(CardResponse::from)
                .toList();
    }

    @Transactional
    public CardResponse update(UUID projectId, UUID cardId, UpdateCardRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        var card = getCard(projectId, cardId);
        card.setTitle(request.title().trim());
        card.setDescription(normalizeDescription(request.description()));
        card.setAssignee(findAssignee(projectId, request.assigneeId()));
        card.setCategory(findCategory(projectId, request.categoryId()));
        card.setPriority(findPriority(projectId, request.priorityId()));
        card.setDueDate(request.dueDate());

        return CardResponse.from(card);
    }

    @Transactional
    public CardResponse move(UUID projectId, UUID cardId, MoveCardRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        var card = getCard(projectId, cardId);
        var targetColumn = getColumn(projectId, request.targetColumnId());
        var sourceCards = cardRepository.findByColumnIdOrderByPositionAsc(card.getColumn().getId());
        var targetCards = cardRepository.findByColumnIdOrderByPositionAsc(targetColumn.getId());

        cardPositionService.moveCard(card, targetColumn, request.targetPosition(), sourceCards, targetCards);

        return CardResponse.from(card);
    }

    @Transactional
    public List<CardResponse> reorder(UUID projectId, UUID columnId, ReorderCardsRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        getColumn(projectId, columnId);

        var cards = cardRepository.findByColumnIdOrderByPositionAsc(columnId);
        cardPositionService.validateCompleteCardOrder(cards, request.cardIds());
        cardPositionService.reorderCards(cards, request.cardIds());

        return cards.stream()
                .sorted(Comparator.comparing(Card::getPosition))
                .map(CardResponse::from)
                .toList();
    }

    @Transactional
    public void delete(UUID projectId, UUID cardId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        var card = getCard(projectId, cardId);
        var columnId = card.getColumn().getId();
        cardRepository.delete(card);

        var remainingCards = cardRepository.findByColumnIdOrderByPositionAsc(columnId)
                .stream()
                .filter(remainingCard -> !remainingCard.getId().equals(cardId))
                .toList();

        cardPositionService.compactCardPositions(remainingCards);
    }

    private BoardColumn getColumn(UUID projectId, UUID columnId) {
        return boardColumnRepository.findByIdAndProjectId(columnId, projectId)
                .orElseThrow(() -> new NotFoundException("Coluna não encontrada neste projeto."));
    }

    private Card getCard(UUID projectId, UUID cardId) {
        return cardRepository.findByIdAndProjectId(cardId, projectId)
                .orElseThrow(() -> new NotFoundException("Card não encontrado neste projeto."));
    }

    private void ensureProjectExists(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }
    }

    private User findAssignee(UUID projectId, UUID assigneeId) {
        if (assigneeId == null) {
            return null;
        }

        return projectMemberRepository.findByProjectIdAndUserId(projectId, assigneeId)
                .map(member -> member.getUser())
                .orElseThrow(() -> new ConflictException("O responsável informado não é membro deste projeto."));
    }

    private ProjectCardCategory findCategory(UUID projectId, UUID categoryId) {
        if (categoryId == null) {
            return null;
        }

        var category = projectCardCategoryRepository.findByIdAndProjectId(categoryId, projectId)
                .orElseThrow(() -> new ConflictException("A categoria informada não pertence a este projeto."));

        if (!category.getActive()) {
            throw new ConflictException("A categoria informada está inativa.");
        }

        return category;
    }

    private ProjectCardPriority findPriorityOrDefault(UUID projectId, UUID priorityId) {
        if (priorityId != null) {
            return findPriority(projectId, priorityId);
        }

        return projectCardPriorityRepository.findByProjectIdAndDefaultPriorityTrueAndActiveTrue(projectId)
                .orElseThrow(() -> new ConflictException("O projeto não possui uma prioridade padrão ativa."));
    }

    private ProjectCardPriority findPriority(UUID projectId, UUID priorityId) {
        var priority = projectCardPriorityRepository.findByIdAndProjectId(priorityId, projectId)
                .orElseThrow(() -> new ConflictException("A prioridade informada não pertence a este projeto."));

        if (!priority.getActive()) {
            throw new ConflictException("A prioridade informada está inativa.");
        }

        return priority;
    }

    private Integer nextCardPosition(UUID columnId) {
        return cardRepository.findTopByColumnIdOrderByPositionDesc(columnId)
                .map(card -> card.getPosition() + 1)
                .orElse(1);
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }
}
