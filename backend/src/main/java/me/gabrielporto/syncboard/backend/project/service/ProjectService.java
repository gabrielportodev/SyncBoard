package me.gabrielporto.syncboard.backend.project.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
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
    private final CardRepository cardRepository;
    private final BoardColumnRepository boardColumnRepository;
    private final ProjectCardCategoryRepository projectCardCategoryRepository;
    private final ProjectCardPriorityRepository projectCardPriorityRepository;
    private final CurrentUserService currentUserService;
    private final ProjectPermissionService projectPermissionService;
    private final EntityManager entityManager;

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

        createDefaultCardOptions(savedProject);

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

        cardRepository.deleteByProjectId(projectId);
        boardColumnRepository.deleteByProjectId(projectId);
        projectCardCategoryRepository.deleteByProjectId(projectId);
        projectCardPriorityRepository.deleteByProjectId(projectId);
        projectMemberRepository.deleteByProjectId(projectId);
        entityManager.clear();
        projectRepository.deleteByIdInBulk(projectId);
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

    private void createDefaultCardOptions(Project project) {
        createDefaultCategory(project, "Task", "#64748b", 1);
        createDefaultCategory(project, "Bug", "#ef4444", 2);
        createDefaultCategory(project, "Feature", "#2563eb", 3);
        createDefaultCategory(project, "Improvement", "#16a34a", 4);
        createDefaultCategory(project, "Documentation", "#9333ea", 5);

        createDefaultPriority(project, "Baixa", "#22c55e", 1, false);
        createDefaultPriority(project, "Média", "#eab308", 2, true);
        createDefaultPriority(project, "Alta", "#f97316", 3, false);
        createDefaultPriority(project, "Urgente", "#dc2626", 4, false);
    }

    private void createDefaultCategory(Project project, String name, String color, Integer position) {
        var category = new ProjectCardCategory();
        category.setProject(project);
        category.setName(name);
        category.setColor(color);
        category.setPosition(position);
        category.setActive(true);
        projectCardCategoryRepository.save(category);
    }

    private void createDefaultPriority(Project project, String name, String color, Integer position, boolean defaultPriority) {
        var priority = new ProjectCardPriority();
        priority.setProject(project);
        priority.setName(name);
        priority.setColor(color);
        priority.setPosition(position);
        priority.setDefaultPriority(defaultPriority);
        priority.setActive(true);
        projectCardPriorityRepository.save(priority);
    }
}
