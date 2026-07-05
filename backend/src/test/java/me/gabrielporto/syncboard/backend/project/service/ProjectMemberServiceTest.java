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

import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.project.domain.Project;
import me.gabrielporto.syncboard.backend.project.domain.ProjectMember;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.dto.AddProjectMemberRequest;
import me.gabrielporto.syncboard.backend.project.dto.UpdateProjectMemberRoleRequest;
import me.gabrielporto.syncboard.backend.project.repository.ProjectMemberRepository;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import me.gabrielporto.syncboard.backend.user.domain.UserRole;
import me.gabrielporto.syncboard.backend.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ProjectMemberServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserService currentUserService;

    private ProjectPermissionService projectPermissionService;
    private ProjectMemberService projectMemberService;

    @BeforeEach
    void setUp() {
        projectPermissionService = new ProjectPermissionService(projectMemberRepository);
        projectMemberService = new ProjectMemberService(projectRepository, projectMemberRepository, userRepository, currentUserService, projectPermissionService);
    }

    @Test
    void shouldAddMemberWhenCurrentUserIsAdmin() {
        var owner = createUser("owner@email.com");
        var admin = createUser("admin@email.com");
        var newUser = createUser("member@email.com");
        var project = createProject(owner);
        var adminMember = createMember(project, admin, ProjectRole.ADMIN);
        var savedMember = createMember(project, newUser, ProjectRole.MEMBER);
        var request = new AddProjectMemberRequest("MEMBER@EMAIL.COM", ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), admin.getId())).thenReturn(Optional.of(adminMember));
        when(userRepository.findByEmail("member@email.com")).thenReturn(Optional.of(newUser));
        when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), newUser.getId())).thenReturn(false);
        when(projectMemberRepository.save(any(ProjectMember.class))).thenReturn(savedMember);

        var response = projectMemberService.addMember(project.getId(), request);

        var memberCaptor = ArgumentCaptor.forClass(ProjectMember.class);
        verify(projectMemberRepository).save(memberCaptor.capture());

        assertThat(memberCaptor.getValue().getUser()).isEqualTo(newUser);
        assertThat(memberCaptor.getValue().getRole()).isEqualTo(ProjectRole.MEMBER);
        assertThat(response.email()).isEqualTo("member@email.com");
        assertThat(response.role()).isEqualTo(ProjectRole.MEMBER);
    }

    @Test
    void shouldRejectAddOwnerMember() {
        var owner = createUser("owner@email.com");
        var project = createProject(owner);
        var ownerMember = createMember(project, owner, ProjectRole.OWNER);
        var request = new AddProjectMemberRequest("user@email.com", ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), owner.getId())).thenReturn(Optional.of(ownerMember));

        assertThatThrownBy(() -> projectMemberService.addMember(project.getId(), request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Não é permitido adicionar outro dono ao projeto.");
    }

    @Test
    void shouldRejectDuplicatedMember() {
        var owner = createUser("owner@email.com");
        var user = createUser("member@email.com");
        var project = createProject(owner);
        var ownerMember = createMember(project, owner, ProjectRole.OWNER);
        var request = new AddProjectMemberRequest("member@email.com", ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), owner.getId())).thenReturn(Optional.of(ownerMember));
        when(userRepository.findByEmail("member@email.com")).thenReturn(Optional.of(user));
        when(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), user.getId())).thenReturn(true);

        assertThatThrownBy(() -> projectMemberService.addMember(project.getId(), request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Este usuário já é membro do projeto.");
    }

    @Test
    void shouldRejectAddUnknownUser() {
        var owner = createUser("owner@email.com");
        var project = createProject(owner);
        var ownerMember = createMember(project, owner, ProjectRole.OWNER);
        var request = new AddProjectMemberRequest("missing@email.com", ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(projectRepository.findById(project.getId())).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), owner.getId())).thenReturn(Optional.of(ownerMember));
        when(userRepository.findByEmail("missing@email.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberService.addMember(project.getId(), request))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Usuário não encontrado.");
    }

    @Test
    void shouldListMembersWhenCurrentUserIsMember() {
        var owner = createUser("owner@email.com");
        var memberUser = createUser("member@email.com");
        var project = createProject(owner);
        var ownerMember = createMember(project, owner, ProjectRole.OWNER);
        var member = createMember(project, memberUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(memberUser);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), memberUser.getId())).thenReturn(Optional.of(member));
        when(projectMemberRepository.findByProjectId(project.getId())).thenReturn(List.of(member, ownerMember));

        var response = projectMemberService.listMembers(project.getId());

        assertThat(response).hasSize(2);
    }

    @Test
    void shouldUpdateMemberRoleWhenCurrentUserIsOwner() {
        var owner = createUser("owner@email.com");
        var targetUser = createUser("member@email.com");
        var project = createProject(owner);
        var ownerMember = createMember(project, owner, ProjectRole.OWNER);
        var targetMember = createMember(project, targetUser, ProjectRole.MEMBER);
        var request = new UpdateProjectMemberRoleRequest(ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), owner.getId())).thenReturn(Optional.of(ownerMember));
        when(projectMemberRepository.findByIdAndProjectId(targetMember.getId(), project.getId())).thenReturn(Optional.of(targetMember));

        var response = projectMemberService.updateRole(project.getId(), targetMember.getId(), request);

        assertThat(targetMember.getRole()).isEqualTo(ProjectRole.ADMIN);
        assertThat(response.role()).isEqualTo(ProjectRole.ADMIN);
    }

    @Test
    void shouldRejectUpdateRoleWhenCurrentUserIsAdmin() {
        var admin = createUser("admin@email.com");
        var targetUser = createUser("member@email.com");
        var project = createProject(createUser("owner@email.com"));
        var adminMember = createMember(project, admin, ProjectRole.ADMIN);
        var targetMember = createMember(project, targetUser, ProjectRole.MEMBER);
        var request = new UpdateProjectMemberRoleRequest(ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), admin.getId())).thenReturn(Optional.of(adminMember));

        assertThatThrownBy(() -> projectMemberService.updateRole(project.getId(), targetMember.getId(), request))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Apenas o dono do projeto pode alterar papéis de membros.");
    }

    @Test
    void shouldRejectUpdateOwnerRole() {
        var owner = createUser("owner@email.com");
        var otherOwner = createUser("other-owner@email.com");
        var project = createProject(owner);
        var ownerMember = createMember(project, owner, ProjectRole.OWNER);
        var targetMember = createMember(project, otherOwner, ProjectRole.OWNER);
        var request = new UpdateProjectMemberRoleRequest(ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), owner.getId())).thenReturn(Optional.of(ownerMember));
        when(projectMemberRepository.findByIdAndProjectId(targetMember.getId(), project.getId())).thenReturn(Optional.of(targetMember));

        assertThatThrownBy(() -> projectMemberService.updateRole(project.getId(), targetMember.getId(), request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Não é permitido alterar o papel do dono do projeto.");
    }

    @Test
    void shouldAllowAdminToRemoveMember() {
        var admin = createUser("admin@email.com");
        var targetUser = createUser("member@email.com");
        var project = createProject(createUser("owner@email.com"));
        var adminMember = createMember(project, admin, ProjectRole.ADMIN);
        var targetMember = createMember(project, targetUser, ProjectRole.MEMBER);

        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), admin.getId())).thenReturn(Optional.of(adminMember));
        when(projectMemberRepository.findByIdAndProjectId(targetMember.getId(), project.getId())).thenReturn(Optional.of(targetMember));

        projectMemberService.removeMember(project.getId(), targetMember.getId());

        verify(projectMemberRepository).delete(targetMember);
    }

    @Test
    void shouldRejectAdminRemovingAnotherAdmin() {
        var admin = createUser("admin@email.com");
        var targetUser = createUser("other-admin@email.com");
        var project = createProject(createUser("owner@email.com"));
        var adminMember = createMember(project, admin, ProjectRole.ADMIN);
        var targetMember = createMember(project, targetUser, ProjectRole.ADMIN);

        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), admin.getId())).thenReturn(Optional.of(adminMember));
        when(projectMemberRepository.findByIdAndProjectId(targetMember.getId(), project.getId())).thenReturn(Optional.of(targetMember));

        assertThatThrownBy(() -> projectMemberService.removeMember(project.getId(), targetMember.getId()))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Você não tem permissão para remover este membro.");
    }

    @Test
    void shouldRejectOwnerRemovingSelf() {
        var owner = createUser("owner@email.com");
        var project = createProject(owner);
        var ownerMember = createMember(project, owner, ProjectRole.OWNER);

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(projectRepository.existsById(project.getId())).thenReturn(true);
        when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), owner.getId())).thenReturn(Optional.of(ownerMember));
        when(projectMemberRepository.findByIdAndProjectId(ownerMember.getId(), project.getId())).thenReturn(Optional.of(ownerMember));

        assertThatThrownBy(() -> projectMemberService.removeMember(project.getId(), ownerMember.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("O dono do projeto não pode sair sem transferir a posse.");
    }

    private User createUser(String email) {
        var user = new User();
        user.setId(UUID.randomUUID());
        user.setName(email.substring(0, email.indexOf('@')));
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
