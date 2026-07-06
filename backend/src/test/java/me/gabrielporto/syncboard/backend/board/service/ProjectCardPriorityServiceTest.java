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
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;
import me.gabrielporto.syncboard.backend.board.dto.CreateProjectCardPriorityRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateProjectCardPriorityRequest;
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
class ProjectCardPriorityServiceTest {

    @Mock
    private ProjectCardPriorityRepository projectCardPriorityRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CurrentUserService currentUserService;

    private ProjectCardPriorityService projectCardPriorityService;

    @BeforeEach
    void setUp() {
        projectCardPriorityService = new ProjectCardPriorityService(
                projectCardPriorityRepository,
                projectRepository,
                currentUserService,
                new ProjectPermissionService(projectMemberRepository)
        );
    }

    @Test
    void shouldCreatePriorityWhenCurrentUserIsAdmin() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.ADMIN);
        var savedPriority = createPriority(project, "Alta", 3, false);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardPriorityRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrue(project.getId(), "Alta")).thenReturn(false);
        when(projectCardPriorityRepository.countByProjectIdAndActiveTrue(project.getId())).thenReturn(2L);
        when(projectCardPriorityRepository.findTopByProjectIdOrderByPositionDesc(project.getId())).thenReturn(Optional.of(createPriority(project, "Média", 2, true)));
        when(projectCardPriorityRepository.save(any(ProjectCardPriority.class))).thenReturn(savedPriority);

        var response = projectCardPriorityService.create(project.getId(), new CreateProjectCardPriorityRequest(" Alta ", "#F97316", false));

        var captor = ArgumentCaptor.forClass(ProjectCardPriority.class);
        verify(projectCardPriorityRepository).save(captor.capture());

        assertThat(captor.getValue().getName()).isEqualTo("Alta");
        assertThat(captor.getValue().getColor()).isEqualTo("#f97316");
        assertThat(captor.getValue().getPosition()).isEqualTo(3);
        assertThat(response.name()).isEqualTo("Alta");
    }

    @Test
    void shouldRejectCreatePriorityWhenCurrentUserIsMember() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> projectCardPriorityService.create(project.getId(), new CreateProjectCardPriorityRequest("Alta", "#f97316", false)))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Você não tem permissão para editar este projeto.");
    }

    @Test
    void shouldMoveDefaultPriorityWhenUpdatingPriorityAsDefault() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var oldDefault = createPriority(project, "Média", 1, true);
        var newDefault = createPriority(project, "Alta", 2, false);
        var member = createMember(project, currentUser, ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardPriorityRepository.findByIdAndProjectId(newDefault.getId(), project.getId())).thenReturn(Optional.of(newDefault));
        when(projectCardPriorityRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrueAndIdNot(project.getId(), "Alta", newDefault.getId())).thenReturn(false);
        when(projectCardPriorityRepository.findByProjectIdOrderByPositionAsc(project.getId())).thenReturn(List.of(oldDefault, newDefault));

        projectCardPriorityService.update(project.getId(), newDefault.getId(), new UpdateProjectCardPriorityRequest("Alta", "#f97316", true, true));

        assertThat(oldDefault.getDefaultPriority()).isFalse();
        assertThat(newDefault.getDefaultPriority()).isTrue();
    }

    @Test
    void shouldRejectDeactivateOnlyActivePriority() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var priority = createPriority(project, "Média", 1, false);
        var member = createMember(project, currentUser, ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardPriorityRepository.findByIdAndProjectId(priority.getId(), project.getId())).thenReturn(Optional.of(priority));
        when(projectCardPriorityRepository.countByProjectIdAndActiveTrue(project.getId())).thenReturn(1L);

        assertThatThrownBy(() -> projectCardPriorityService.delete(project.getId(), priority.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Não é possível desativar a única prioridade ativa do projeto.");
    }

    @Test
    void shouldRejectDeactivateDefaultPriority() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var priority = createPriority(project, "Média", 1, true);
        var member = createMember(project, currentUser, ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardPriorityRepository.findByIdAndProjectId(priority.getId(), project.getId())).thenReturn(Optional.of(priority));
        when(projectCardPriorityRepository.countByProjectIdAndActiveTrue(project.getId())).thenReturn(2L);

        assertThatThrownBy(() -> projectCardPriorityService.delete(project.getId(), priority.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Defina outra prioridade padrão antes de desativar esta prioridade.");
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

    private ProjectCardPriority createPriority(Project project, String name, Integer position, boolean defaultPriority) {
        var priority = new ProjectCardPriority();
        priority.setId(UUID.randomUUID());
        priority.setProject(project);
        priority.setName(name);
        priority.setColor("#f97316");
        priority.setPosition(position);
        priority.setDefaultPriority(defaultPriority);
        priority.setActive(true);
        priority.setCreatedAt(Instant.now());
        priority.setUpdatedAt(Instant.now());
        return priority;
    }
}
