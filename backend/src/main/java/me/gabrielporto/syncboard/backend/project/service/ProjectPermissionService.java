package me.gabrielporto.syncboard.backend.project.service;

import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.project.domain.ProjectMember;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.repository.ProjectMemberRepository;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;
import me.gabrielporto.syncboard.backend.user.domain.User;

@Service
@RequiredArgsConstructor
public class ProjectPermissionService {

    private final ProjectMemberRepository projectMemberRepository;

    public ProjectMember requireMember(UUID projectId, User user) {
        return projectMemberRepository.findByProjectIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new AccessDeniedException("Você não tem permissão para acessar este projeto."));
    }

    public ProjectRole requireRole(UUID projectId, User user) {
        return requireMember(projectId, user).getRole();
    }

    public void requireCanEditProject(UUID projectId, User user) {
        var role = requireRole(projectId, user);

        if (role != ProjectRole.OWNER && role != ProjectRole.ADMIN) {
            throw new AccessDeniedException("Você não tem permissão para editar este projeto.");
        }
    }

    public void requireCanDeleteProject(UUID projectId, User user) {
        var role = requireRole(projectId, user);

        if (role != ProjectRole.OWNER) {
            throw new AccessDeniedException("Você não tem permissão para excluir este projeto.");
        }
    }

    public void requireCanManageMembers(UUID projectId, User user) {
        var role = requireRole(projectId, user);

        if (role != ProjectRole.OWNER && role != ProjectRole.ADMIN) {
            throw new AccessDeniedException("Você não tem permissão para gerenciar membros neste projeto.");
        }
    }

    public void requireCanChangeRole(UUID projectId, User user) {
        var role = requireRole(projectId, user);

        if (role != ProjectRole.OWNER) {
            throw new AccessDeniedException("Apenas o dono do projeto pode alterar papéis de membros.");
        }
    }

    public ProjectMember getProjectMember(UUID projectId, UUID memberId) {
        return projectMemberRepository.findByIdAndProjectId(memberId, projectId)
                .orElseThrow(() -> new NotFoundException("Membro não encontrado."));
    }
}
