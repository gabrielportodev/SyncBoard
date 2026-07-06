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
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;
import me.gabrielporto.syncboard.backend.board.dto.CreateProjectCardCategoryRequest;
import me.gabrielporto.syncboard.backend.board.dto.ReorderCardCategoriesRequest;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardCategoryRepository;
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
class ProjectCardCategoryServiceTest {

    @Mock
    private ProjectCardCategoryRepository projectCardCategoryRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CurrentUserService currentUserService;

    private ProjectCardCategoryService projectCardCategoryService;

    @BeforeEach
    void setUp() {
        projectCardCategoryService = new ProjectCardCategoryService(
                projectCardCategoryRepository,
                projectRepository,
                currentUserService,
                new ProjectPermissionService(projectMemberRepository)
        );
    }

    @Test
    void shouldCreateCategoryWhenCurrentUserIsAdmin() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.ADMIN);
        var savedCategory = createCategory(project, "Bug", 3);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardCategoryRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrue(project.getId(), "Bug")).thenReturn(false);
        when(projectCardCategoryRepository.findTopByProjectIdOrderByPositionDesc(project.getId())).thenReturn(Optional.of(createCategory(project, "Task", 2)));
        when(projectCardCategoryRepository.save(any(ProjectCardCategory.class))).thenReturn(savedCategory);

        var response = projectCardCategoryService.create(project.getId(), new CreateProjectCardCategoryRequest(" Bug ", "#EF4444"));

        var captor = ArgumentCaptor.forClass(ProjectCardCategory.class);
        verify(projectCardCategoryRepository).save(captor.capture());

        assertThat(captor.getValue().getName()).isEqualTo("Bug");
        assertThat(captor.getValue().getColor()).isEqualTo("#ef4444");
        assertThat(captor.getValue().getPosition()).isEqualTo(3);
        assertThat(response.name()).isEqualTo("Bug");
    }

    @Test
    void shouldRejectCreateCategoryWhenCurrentUserIsMember() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> projectCardCategoryService.create(project.getId(), new CreateProjectCardCategoryRequest("Bug", "#ef4444")))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Você não tem permissão para editar este projeto.");
    }

    @Test
    void shouldRejectDuplicatedCategoryName() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var member = createMember(project, currentUser, ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardCategoryRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrue(project.getId(), "Bug")).thenReturn(true);

        assertThatThrownBy(() -> projectCardCategoryService.create(project.getId(), new CreateProjectCardCategoryRequest("Bug", "#ef4444")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Já existe uma categoria com este nome neste projeto.");
    }

    @Test
    void shouldDeactivateCategory() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var category = createCategory(project, "Bug", 1);
        var member = createMember(project, currentUser, ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardCategoryRepository.findByIdAndProjectId(category.getId(), project.getId())).thenReturn(Optional.of(category));

        projectCardCategoryService.delete(project.getId(), category.getId());

        assertThat(category.getActive()).isFalse();
    }

    @Test
    void shouldRejectInvalidReorderList() {
        var currentUser = createUser();
        var project = createProject(currentUser);
        var category = createCategory(project, "Bug", 1);
        var member = createMember(project, currentUser, ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), currentUser.getId())).thenReturn(Optional.of(member));
        when(projectCardCategoryRepository.findByProjectIdAndActiveTrueOrderByPositionAsc(project.getId())).thenReturn(List.of(category));

        assertThatThrownBy(() -> projectCardCategoryService.reorder(project.getId(), new ReorderCardCategoriesRequest(List.of(UUID.randomUUID()))))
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

    private ProjectCardCategory createCategory(Project project, String name, Integer position) {
        var category = new ProjectCardCategory();
        category.setId(UUID.randomUUID());
        category.setProject(project);
        category.setName(name);
        category.setColor("#ef4444");
        category.setPosition(position);
        category.setActive(true);
        category.setCreatedAt(Instant.now());
        category.setUpdatedAt(Instant.now());
        return category;
    }
}
