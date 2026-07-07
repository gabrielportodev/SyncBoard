package me.gabrielporto.syncboard.backend.project.service;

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

import jakarta.persistence.EntityManager;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;
import me.gabrielporto.syncboard.backend.board.repository.BoardColumnRepository;
import me.gabrielporto.syncboard.backend.board.repository.CardRepository;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardCategoryRepository;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardPriorityRepository;
import me.gabrielporto.syncboard.backend.project.domain.Project;
import me.gabrielporto.syncboard.backend.project.domain.ProjectMember;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.dto.CreateProjectRequest;
import me.gabrielporto.syncboard.backend.project.dto.UpdateProjectRequest;
import me.gabrielporto.syncboard.backend.project.repository.ProjectMemberRepository;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import me.gabrielporto.syncboard.backend.user.domain.UserRole;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private BoardColumnRepository boardColumnRepository;

    @Mock
    private ProjectCardCategoryRepository projectCardCategoryRepository;

    @Mock
    private ProjectCardPriorityRepository projectCardPriorityRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private EntityManager entityManager;

    private ProjectPermissionService projectPermissionService;
    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        projectPermissionService = new ProjectPermissionService(projectMemberRepository);
        projectService = new ProjectService(
                projectRepository,
                projectMemberRepository,
                cardRepository,
                boardColumnRepository,
                projectCardCategoryRepository,
                projectCardPriorityRepository,
                currentUserService,
                projectPermissionService,
                entityManager
        );
    }

    @Test
    void shouldCreateProjectWithCurrentUserAsOwner() {
        var currentUser = createUser("gabriel@email.com");
        var savedProject = createProject(currentUser);
        var request = new CreateProjectRequest(" SyncBoard ", " Projeto Kanban ");

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.save(any(Project.class))).thenReturn(savedProject);

        var response = projectService.create(request);

        var projectCaptor = ArgumentCaptor.forClass(Project.class);
        var memberCaptor = ArgumentCaptor.forClass(ProjectMember.class);
        var categoryCaptor = ArgumentCaptor.forClass(ProjectCardCategory.class);
        var priorityCaptor = ArgumentCaptor.forClass(ProjectCardPriority.class);
        verify(projectRepository).save(projectCaptor.capture());
        verify(projectMemberRepository).save(memberCaptor.capture());
        verify(projectCardCategoryRepository, org.mockito.Mockito.times(5)).save(categoryCaptor.capture());
        verify(projectCardPriorityRepository, org.mockito.Mockito.times(4)).save(priorityCaptor.capture());

        assertThat(projectCaptor.getValue().getName()).isEqualTo("SyncBoard");
        assertThat(projectCaptor.getValue().getDescription()).isEqualTo("Projeto Kanban");
        assertThat(projectCaptor.getValue().getOwner()).isEqualTo(currentUser);
        assertThat(memberCaptor.getValue().getUser()).isEqualTo(currentUser);
        assertThat(memberCaptor.getValue().getRole()).isEqualTo(ProjectRole.OWNER);
        assertThat(categoryCaptor.getAllValues()).extracting(ProjectCardCategory::getName)
                .containsExactly("Task", "Bug", "Feature", "Improvement", "Documentation");
        assertThat(priorityCaptor.getAllValues()).extracting(ProjectCardPriority::getName)
                .containsExactly("Baixa", "Média", "Alta", "Urgente");
        assertThat(priorityCaptor.getAllValues()).filteredOn(ProjectCardPriority::getDefaultPriority)
                .extracting(ProjectCardPriority::getName)
                .containsExactly("Média");
        assertThat(response.currentUserRole()).isEqualTo(ProjectRole.OWNER);
    }

    @Test
    void shouldListOnlyCurrentUserProjects() {
        var currentUser = createUser("gabriel@email.com");
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectMemberRepository.findByUserIdOrderByProjectUpdatedAtDesc(currentUser.getId())).thenReturn(List.of(member));

        var response = projectService.listCurrentUserProjects();

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().id()).isEqualTo(project.getId());
        assertThat(response.getFirst().currentUserRole()).isEqualTo(ProjectRole.ADMIN);
    }

    @Test
    void shouldFindProjectWhenCurrentUserIsMember() {
        var currentUser = createUser("gabriel@email.com");
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));

        var response = projectService.findById(project.getId());

        assertThat(response.id()).isEqualTo(project.getId());
        assertThat(response.currentUserRole()).isEqualTo(ProjectRole.MEMBER);
    }

    @Test
    void shouldRejectFindProjectWhenCurrentUserIsNotMember() {
        var currentUser = createUser("gabriel@email.com");
        var project = createProject(createUser("owner@email.com"));

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.findById(project.getId()))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Você não tem permissão para acessar este projeto.");
    }

    @Test
    void shouldRejectMissingProject() {
        var currentUser = createUser("gabriel@email.com");
        var projectId = UUID.randomUUID();

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.findById(projectId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Projeto não encontrado.");
    }

    @Test
    void shouldUpdateProjectWhenCurrentUserIsAdmin() {
        var currentUser = createUser("admin@email.com");
        var project = createProject(createUser("owner@email.com"));
        var member = createMember(project, currentUser, ProjectRole.ADMIN);
        var request = new UpdateProjectRequest(" Novo Nome ", " Nova descrição ");

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));

        var response = projectService.update(project.getId(), request);

        assertThat(project.getName()).isEqualTo("Novo Nome");
        assertThat(project.getDescription()).isEqualTo("Nova descrição");
        assertThat(response.currentUserRole()).isEqualTo(ProjectRole.ADMIN);
    }

    @Test
    void shouldRejectUpdateWhenCurrentUserIsMember() {
        var currentUser = createUser("member@email.com");
        var project = createProject(createUser("owner@email.com"));
        var member = createMember(project, currentUser, ProjectRole.MEMBER);
        var request = new UpdateProjectRequest("Novo Nome", null);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> projectService.update(project.getId(), request))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Você não tem permissão para editar este projeto.");
    }

    @Test
    void shouldDeleteProjectWhenCurrentUserIsOwner() {
        var currentUser = createUser("owner@email.com");
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));

        projectService.delete(project.getId());

        verify(cardRepository).deleteByProjectId(project.getId());
        verify(boardColumnRepository).deleteByProjectId(project.getId());
        verify(projectCardCategoryRepository).deleteByProjectId(project.getId());
        verify(projectCardPriorityRepository).deleteByProjectId(project.getId());
        verify(projectMemberRepository).deleteByProjectId(project.getId());
        verify(entityManager).clear();
        verify(projectRepository).deleteByIdInBulk(project.getId());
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
        project.setDescription("Projeto Kanban");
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
        member.setCreatedAt(Instant.now());
        member.setUpdatedAt(Instant.now());
        return member;
    }
}
