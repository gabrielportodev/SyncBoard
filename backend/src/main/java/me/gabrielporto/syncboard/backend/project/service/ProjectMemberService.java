package me.gabrielporto.syncboard.backend.project.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.project.domain.ProjectMember;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.dto.AddProjectMemberRequest;
import me.gabrielporto.syncboard.backend.project.dto.ProjectMemberResponse;
import me.gabrielporto.syncboard.backend.project.dto.UpdateProjectMemberRoleRequest;
import me.gabrielporto.syncboard.backend.project.repository.ProjectMemberRepository;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import me.gabrielporto.syncboard.backend.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class ProjectMemberService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final ProjectPermissionService projectPermissionService;

    @Transactional
    public ProjectMemberResponse addMember(UUID projectId, AddProjectMemberRequest request) {
        var currentUser = currentUserService.getCurrentUser();
        var project = projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Projeto não encontrado."));

        projectPermissionService.requireCanManageMembers(projectId, currentUser);
        validateAssignableRole(request.role());

        var user = userRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(() -> new NotFoundException("Usuário não encontrado."));

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, user.getId())) {
            throw new ConflictException("Este usuário já é membro do projeto.");
        }

        var member = new ProjectMember();
        member.setProject(project);
        member.setUser(user);
        member.setRole(request.role());

        return ProjectMemberResponse.from(projectMemberRepository.save(member));
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> listMembers(UUID projectId) {
        var currentUser = currentUserService.getCurrentUser();

        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }

        projectPermissionService.requireMember(projectId, currentUser);

        return projectMemberRepository.findByProjectId(projectId)
                .stream()
                .sorted(Comparator.comparing(ProjectMember::getRole)
                        .thenComparing(member -> member.getUser().getName(), String.CASE_INSENSITIVE_ORDER))
                .map(ProjectMemberResponse::from)
                .toList();
    }

    @Transactional
    public ProjectMemberResponse updateRole(UUID projectId, UUID memberId, UpdateProjectMemberRoleRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }

        projectPermissionService.requireCanChangeRole(projectId, currentUser);
        validateAssignableRole(request.role());

        var member = projectPermissionService.getProjectMember(projectId, memberId);
        validateCanChangeTargetRole(currentUser, member);

        member.setRole(request.role());

        return ProjectMemberResponse.from(member);
    }

    @Transactional
    public void removeMember(UUID projectId, UUID memberId) {
        var currentUser = currentUserService.getCurrentUser();

        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }

        var currentMember = projectPermissionService.requireMember(projectId, currentUser);
        var targetMember = projectPermissionService.getProjectMember(projectId, memberId);

        validateCanRemoveMember(currentUser, currentMember, targetMember);

        projectMemberRepository.delete(targetMember);
    }

    private void validateAssignableRole(ProjectRole role) {
        if (role == ProjectRole.OWNER) {
            throw new ConflictException("Não é permitido adicionar outro dono ao projeto.");
        }
    }

    private void validateCanChangeTargetRole(User currentUser, ProjectMember targetMember) {
        if (targetMember.getUser().getId().equals(currentUser.getId())) {
            throw new ConflictException("Não é permitido alterar o próprio papel.");
        }

        if (targetMember.getRole() == ProjectRole.OWNER) {
            throw new ConflictException("Não é permitido alterar o papel do dono do projeto.");
        }
    }

    private void validateCanRemoveMember(User currentUser, ProjectMember currentMember, ProjectMember targetMember) {
        var isRemovingSelf = targetMember.getUser().getId().equals(currentUser.getId());

        if (targetMember.getRole() == ProjectRole.OWNER) {
            if (isRemovingSelf) {
                throw new ConflictException("O dono do projeto não pode sair sem transferir a posse.");
            }

            throw new ConflictException("Não é permitido remover o dono do projeto.");
        }

        if (isRemovingSelf) {
            return;
        }

        if (currentMember.getRole() == ProjectRole.MEMBER) {
            throw new AccessDeniedException("Você não tem permissão para remover este membro.");
        }

        if (currentMember.getRole() == ProjectRole.ADMIN && targetMember.getRole() != ProjectRole.MEMBER) {
            throw new AccessDeniedException("Você não tem permissão para remover este membro.");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
