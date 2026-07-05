package me.gabrielporto.syncboard.backend.project.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.project.domain.Project;
import me.gabrielporto.syncboard.backend.project.domain.ProjectMember;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.dto.CreateProjectRequest;
import me.gabrielporto.syncboard.backend.project.dto.ProjectResponse;
import me.gabrielporto.syncboard.backend.project.dto.UpdateProjectRequest;
import me.gabrielporto.syncboard.backend.project.repository.ProjectMemberRepository;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final CurrentUserService currentUserService;
    private final ProjectPermissionService projectPermissionService;

    @Transactional
    public ProjectResponse create(CreateProjectRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        var project = new Project();
        project.setName(request.name().trim());
        project.setDescription(normalizeDescription(request.description()));
        project.setOwner(currentUser);

        var savedProject = projectRepository.save(project);

        var ownerMember = new ProjectMember();
        ownerMember.setProject(savedProject);
        ownerMember.setUser(currentUser);
        ownerMember.setRole(ProjectRole.OWNER);
        projectMemberRepository.save(ownerMember);

        return ProjectResponse.from(savedProject, ProjectRole.OWNER);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listCurrentUserProjects() {
        var currentUser = currentUserService.getCurrentUser();

        return projectMemberRepository.findByUserIdOrderByProjectUpdatedAtDesc(currentUser.getId())
                .stream()
                .map(member -> ProjectResponse.from(member.getProject(), member.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(UUID projectId) {
        var currentUser = currentUserService.getCurrentUser();
        var project = getProject(projectId);
        var currentUserRole = projectPermissionService.requireRole(projectId, currentUser);

        return ProjectResponse.from(project, currentUserRole);
    }

    @Transactional
    public ProjectResponse update(UUID projectId, UpdateProjectRequest request) {
        var currentUser = currentUserService.getCurrentUser();
        var project = getProject(projectId);

        projectPermissionService.requireCanEditProject(projectId, currentUser);

        project.setName(request.name().trim());
        project.setDescription(normalizeDescription(request.description()));

        return ProjectResponse.from(project, projectPermissionService.requireRole(projectId, currentUser));
    }

    @Transactional
    public void delete(UUID projectId) {
        var currentUser = currentUserService.getCurrentUser();
        var project = getProject(projectId);

        projectPermissionService.requireCanDeleteProject(projectId, currentUser);

        projectMemberRepository.deleteByProjectId(projectId);
        projectRepository.delete(project);
    }

    private Project getProject(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Projeto não encontrado."));
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }
}
