package me.gabrielporto.syncboard.backend.board.service;

import java.time.Instant;
import java.time.LocalDate;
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

import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.board.domain.BoardColumn;
import me.gabrielporto.syncboard.backend.board.domain.Card;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;
import me.gabrielporto.syncboard.backend.board.dto.CreateCardRequest;
import me.gabrielporto.syncboard.backend.board.dto.MoveCardRequest;
import me.gabrielporto.syncboard.backend.board.repository.BoardColumnRepository;
import me.gabrielporto.syncboard.backend.board.repository.CardRepository;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardCategoryRepository;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardPriorityRepository;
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
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private BoardColumnRepository boardColumnRepository;

    @Mock
    private ProjectCardCategoryRepository projectCardCategoryRepository;

    @Mock
    private ProjectCardPriorityRepository projectCardPriorityRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CurrentUserService currentUserService;

    private CardService cardService;

    @BeforeEach
    void setUp() {
        var projectPermissionService = new ProjectPermissionService(projectMemberRepository);
        var cardPositionService = new CardPositionService();
        cardService = new CardService(
                cardRepository,
                boardColumnRepository,
                projectCardCategoryRepository,
                projectCardPriorityRepository,
                projectRepository,
                projectMemberRepository,
                currentUserService,
                projectPermissionService,
                cardPositionService
        );
    }

    @Test
    void shouldCreateCardWithMediumPriorityWhenPriorityIsMissing() {
        var currentUser = createUser("gabriel@email.com");
        var project = createProject(currentUser);
        var column = createColumn(project, "Backlog", 1);
        var existingCard = createCard(project, column, currentUser, 2);
        var savedCard = createCard(project, column, currentUser, 3);
        var category = createCategory(project, "Task", 1);
        var defaultPriority = createPriority(project, "Média", 2, true);
        var member = createMember(project, currentUser, ProjectRole.MEMBER);
        savedCard.setCategory(category);
        savedCard.setPriority(defaultPriority);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(boardColumnRepository.findByIdAndProjectId(column.getId(), project.getId())).thenReturn(Optional.of(column));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardCategoryRepository.findByIdAndProjectId(category.getId(), project.getId())).thenReturn(Optional.of(category));
        when(projectCardPriorityRepository.findByProjectIdAndDefaultPriorityTrueAndActiveTrue(project.getId())).thenReturn(Optional.of(defaultPriority));
        when(cardRepository.findTopByColumnIdOrderByPositionDesc(column.getId())).thenReturn(Optional.of(existingCard));
        when(cardRepository.save(any(Card.class))).thenReturn(savedCard);

        var request = new CreateCardRequest(" Criar card ", " Descrição ", null, category.getId(), null, LocalDate.parse("2026-07-10"));
        var response = cardService.create(project.getId(), column.getId(), request);

        var captor = ArgumentCaptor.forClass(Card.class);
        verify(cardRepository).save(captor.capture());

        assertThat(captor.getValue().getTitle()).isEqualTo("Criar card");
        assertThat(captor.getValue().getDescription()).isEqualTo("Descrição");
        assertThat(captor.getValue().getCategory()).isEqualTo(category);
        assertThat(captor.getValue().getPriority()).isEqualTo(defaultPriority);
        assertThat(captor.getValue().getPosition()).isEqualTo(3);
        assertThat(response.priority().id()).isEqualTo(defaultPriority.getId());
    }

    @Test
    void shouldRejectCardAssigneeOutsideProject() {
        var currentUser = createUser("gabriel@email.com");
        var assigneeId = UUID.randomUUID();
        var project = createProject(currentUser);
        var column = createColumn(project, "Backlog", 1);
        var member = createMember(project, currentUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(boardColumnRepository.findByIdAndProjectId(column.getId(), project.getId())).thenReturn(Optional.of(column));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), assigneeId)).thenReturn(Optional.empty());

        var request = new CreateCardRequest("Criar card", null, assigneeId, null, null, null);

        assertThatThrownBy(() -> cardService.create(project.getId(), column.getId(), request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("O responsável informado não é membro deste projeto.");
    }

    @Test
    void shouldMoveCardToAnotherColumnAndReorganizePositions() {
        var currentUser = createUser("gabriel@email.com");
        var project = createProject(currentUser);
        var sourceColumn = createColumn(project, "Backlog", 1);
        var targetColumn = createColumn(project, "Done", 2);
        var card = createCard(project, sourceColumn, currentUser, 1);
        var otherSourceCard = createCard(project, sourceColumn, currentUser, 2);
        var targetCard = createCard(project, targetColumn, currentUser, 1);
        var member = createMember(project, currentUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(cardRepository.findByIdAndProjectId(card.getId(), project.getId())).thenReturn(Optional.of(card));
        when(boardColumnRepository.findByIdAndProjectId(targetColumn.getId(), project.getId())).thenReturn(Optional.of(targetColumn));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(cardRepository.findByColumnIdOrderByPositionAsc(sourceColumn.getId())).thenReturn(List.of(card, otherSourceCard));
        when(cardRepository.findByColumnIdOrderByPositionAsc(targetColumn.getId())).thenReturn(List.of(targetCard));

        var response = cardService.move(project.getId(), card.getId(), new MoveCardRequest(targetColumn.getId(), 2));

        assertThat(card.getColumn()).isEqualTo(targetColumn);
        assertThat(card.getPosition()).isEqualTo(2);
        assertThat(otherSourceCard.getPosition()).isEqualTo(1);
        assertThat(response.columnId()).isEqualTo(targetColumn.getId());
    }

    private User createUser(String email) {
        var user = new User();
        user.setId(UUID.randomUUID());
        user.setName("User Test");
        user.setEmail(email);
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

    private Card createCard(Project project, BoardColumn column, User createdBy, Integer position) {
        var card = new Card();
        card.setId(UUID.randomUUID());
        card.setProject(project);
        card.setColumn(column);
        card.setTitle("Criar card");
        card.setPriority(createPriority(project, "Média", 2, true));
        card.setPosition(position);
        card.setCreatedBy(createdBy);
        card.setCreatedAt(Instant.now());
        card.setUpdatedAt(Instant.now());
        return card;
    }

    private ProjectCardCategory createCategory(Project project, String name, Integer position) {
        var category = new ProjectCardCategory();
        category.setId(UUID.randomUUID());
        category.setProject(project);
        category.setName(name);
        category.setColor("#64748b");
        category.setPosition(position);
        category.setActive(true);
        category.setCreatedAt(Instant.now());
        category.setUpdatedAt(Instant.now());
        return category;
    }

    private ProjectCardPriority createPriority(Project project, String name, Integer position, boolean defaultPriority) {
        var priority = new ProjectCardPriority();
        priority.setId(UUID.randomUUID());
        priority.setProject(project);
        priority.setName(name);
        priority.setColor("#eab308");
        priority.setPosition(position);
        priority.setDefaultPriority(defaultPriority);
        priority.setActive(true);
        priority.setCreatedAt(Instant.now());
        priority.setUpdatedAt(Instant.now());
        return priority;
    }
}
