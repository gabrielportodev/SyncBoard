package me.gabrielporto.syncboard.backend.board.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.board.domain.BoardColumn;
import me.gabrielporto.syncboard.backend.board.dto.CreateBoardColumnRequest;
import me.gabrielporto.syncboard.backend.board.dto.ReorderBoardColumnsRequest;
import me.gabrielporto.syncboard.backend.board.repository.BoardColumnRepository;
import me.gabrielporto.syncboard.backend.board.repository.CardRepository;
import me.gabrielporto.syncboard.backend.project.domain.Project;
import me.gabrielporto.syncboard.backend.project.domain.ProjectMember;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.repository.ProjectMemberRepository;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.project.service.ProjectPermissionService;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import me.gabrielporto.syncboard.backend.user.domain.UserRole;

@ExtendWith(MockitoExtension.class)
class BoardColumnServiceTest {

    @Mock
    private BoardColumnRepository boardColumnRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CurrentUserService currentUserService;

    private BoardColumnService boardColumnService;

    @BeforeEach
    void setUp() {
        var projectPermissionService = new ProjectPermissionService(projectMemberRepository);
        var cardPositionService = new CardPositionService();
        boardColumnService = new BoardColumnService(
                boardColumnRepository,
                cardRepository,
                projectRepository,
                currentUserService,
                projectPermissionService,
                cardPositionService
        );
    }

    @Test
    void shouldCreateColumnInNextPositionWhenCurrentUserIsAdmin() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var existingColumn = createColumn(project, "A Fazer", 2);
        var savedColumn = createColumn(project, "Em progresso", 3);
        var member = createMember(project, currentUser, ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(boardColumnRepository.existsByProjectIdAndNameIgnoreCase(project.getId(), "Em progresso")).thenReturn(false);
        when(boardColumnRepository.findTopByProjectIdOrderByPositionDesc(project.getId())).thenReturn(Optional.of(existingColumn));
        when(boardColumnRepository.save(any(BoardColumn.class))).thenReturn(savedColumn);

        var response = boardColumnService.create(project.getId(), new CreateBoardColumnRequest(" Em progresso "));

        var captor = ArgumentCaptor.forClass(BoardColumn.class);
        verify(boardColumnRepository).save(captor.capture());

        assertThat(captor.getValue().getName()).isEqualTo("Em progresso");
        assertThat(captor.getValue().getPosition()).isEqualTo(3);
        assertThat(response.position()).isEqualTo(3);
    }

    @Test
    void shouldRejectCreateColumnWhenCurrentUserIsMember() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> boardColumnService.create(project.getId(), new CreateBoardColumnRequest("Backlog")))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Você não tem permissão para gerenciar colunas neste projeto.");
    }

    @Test
    void shouldRejectDeleteColumnWithCards() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var column = createColumn(project, "Backlog", 1);
        var member = createMember(project, currentUser, ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(boardColumnRepository.findByIdAndProjectId(column.getId(), project.getId())).thenReturn(Optional.of(column));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(cardRepository.existsByColumnId(column.getId())).thenReturn(true);

        assertThatThrownBy(() -> boardColumnService.delete(project.getId(), column.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Não é possível excluir uma coluna que possui cards.");
    }

    @Test
    void shouldRejectReorderColumnsWithDuplicatedIds() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var firstColumn = createColumn(project, "Backlog", 1);
        var secondColumn = createColumn(project, "Done", 2);
        var member = createMember(project, currentUser, ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(boardColumnRepository.findByProjectIdOrderByPositionAsc(project.getId())).thenReturn(List.of(firstColumn, secondColumn));

        assertThatThrownBy(() -> boardColumnService.reorder(project.getId(), new ReorderBoardColumnsRequest(List.of(firstColumn.getId(), firstColumn.getId()))))
                .isInstanceOf(ConflictException.class)
                .hasMessage("A lista enviada para reordenação é inválida.");
    }

    private User createUser() {
        var user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Gabriel Porto");
        user.setEmail("gabriel@email.com");
        user.setPassword("password");
        user.setRole(UserRole.USER);
        return user;
    }

    private Project createProject(User owner) {
        var project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("SyncBoard");
        project.setOwner(owner);
        project.setCreatedAt(Instant.now());
        project.setUpdatedAt(Instant.now());
        return project;
    }

    private ProjectMember createMember(Project project, User user, ProjectRole role) {
        var member = new ProjectMember();
        member.setId(UUID.randomUUID());
        member.setProject(project);
        member.setUser(user);
        member.setRole(role);
        return member;
    }

    private BoardColumn createColumn(Project project, String name, Integer position) {
        var column = new BoardColumn();
        column.setId(UUID.randomUUID());
        column.setProject(project);
        column.setName(name);
        column.setPosition(position);
        column.setCreatedAt(Instant.now());
        column.setUpdatedAt(Instant.now());
        return column;
    }
}
