package me.gabrielporto.syncboard.backend.board.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;
import me.gabrielporto.syncboard.backend.board.dto.CreateProjectCardPriorityRequest;
import me.gabrielporto.syncboard.backend.board.dto.ProjectCardPriorityResponse;
import me.gabrielporto.syncboard.backend.board.dto.ReorderCardPrioritiesRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateProjectCardPriorityRequest;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardPriorityRepository;
import me.gabrielporto.syncboard.backend.project.domain.Project;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.project.service.ProjectPermissionService;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;

@Service
@RequiredArgsConstructor
public class ProjectCardPriorityService {

    private final ProjectCardPriorityRepository projectCardPriorityRepository;
    private final ProjectRepository projectRepository;
    private final CurrentUserService currentUserService;
    private final ProjectPermissionService projectPermissionService;

    @Transactional
    public ProjectCardPriorityResponse create(UUID projectId, CreateProjectCardPriorityRequest request) {
        var currentUser = currentUserService.getCurrentUser();
        var project = getProject(projectId);

        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var name = normalizeName(request.name());
        ensureNameAvailable(projectId, name);

        var activePriorities = projectCardPriorityRepository.countByProjectIdAndActiveTrue(projectId);
        var defaultPriority = activePriorities == 0 || Boolean.TRUE.equals(request.defaultPriority());
        if (defaultPriority) {
            clearDefaultPriority(projectId);
        }

        var priority = new ProjectCardPriority();
        priority.setProject(project);
        priority.setName(name);
        priority.setColor(normalizeColor(request.color()));
        priority.setPosition(nextPosition(projectId));
        priority.setDefaultPriority(defaultPriority);
        priority.setActive(true);

        return ProjectCardPriorityResponse.from(projectCardPriorityRepository.save(priority));
    }

    @Transactional(readOnly = true)
    public List<ProjectCardPriorityResponse> listByProject(UUID projectId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        return projectCardPriorityRepository.findByProjectIdAndActiveTrueOrderByPositionAsc(projectId)
                .stream()
                .map(ProjectCardPriorityResponse::from)
                .toList();
    }

    @Transactional
    public ProjectCardPriorityResponse update(UUID projectId, UUID priorityId, UpdateProjectCardPriorityRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var priority = getPriority(projectId, priorityId);
        var name = normalizeName(request.name());
        if (request.active() && projectCardPriorityRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrueAndIdNot(projectId, name, priorityId)) {
            throw new ConflictException("Já existe uma prioridade com este nome neste projeto.");
        }

        if (!request.active()) {
            ensureCanDeactivate(priority, projectId);
        }

        if (request.active() && request.defaultPriority()) {
            clearDefaultPriority(projectId);
        }

        priority.setName(name);
        priority.setColor(normalizeColor(request.color()));
        priority.setActive(request.active());
        priority.setDefaultPriority(request.active() && request.defaultPriority());

        return ProjectCardPriorityResponse.from(priority);
    }

    @Transactional
    public List<ProjectCardPriorityResponse> reorder(UUID projectId, ReorderCardPrioritiesRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var priorities = projectCardPriorityRepository.findByProjectIdAndActiveTrueOrderByPositionAsc(projectId);
        validateCompleteOrder(priorities, request.priorityIds());

        for (var index = 0; index < request.priorityIds().size(); index++) {
            var priorityId = request.priorityIds().get(index);
            var position = index + 1;
            priorities.stream()
                    .filter(priority -> priority.getId().equals(priorityId))
                    .findFirst()
                    .ifPresent(priority -> priority.setPosition(position));
        }

        return priorities.stream()
                .sorted(Comparator.comparing(ProjectCardPriority::getPosition))
                .map(ProjectCardPriorityResponse::from)
                .toList();
    }

    @Transactional
    public void delete(UUID projectId, UUID priorityId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var priority = getPriority(projectId, priorityId);
        ensureCanDeactivate(priority, projectId);
        priority.setActive(false);
        priority.setDefaultPriority(false);
    }

    private Project getProject(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new NotFoundException("Projeto não encontrado."));
    }

    private void ensureProjectExists(UUID projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new NotFoundException("Projeto não encontrado.");
        }
    }

    private ProjectCardPriority getPriority(UUID projectId, UUID priorityId) {
        return projectCardPriorityRepository.findByIdAndProjectId(priorityId, projectId)
                .orElseThrow(() -> new NotFoundException("Prioridade não encontrada neste projeto."));
    }

    private void ensureNameAvailable(UUID projectId, String name) {
        if (projectCardPriorityRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrue(projectId, name)) {
            throw new ConflictException("Já existe uma prioridade com este nome neste projeto.");
        }
    }

    private void ensureCanDeactivate(ProjectCardPriority priority, UUID projectId) {
        if (projectCardPriorityRepository.countByProjectIdAndActiveTrue(projectId) <= 1) {
            throw new ConflictException("Não é possível desativar a única prioridade ativa do projeto.");
        }

        if (priority.getDefaultPriority()) {
            throw new ConflictException("Defina outra prioridade padrão antes de desativar esta prioridade.");
        }
    }

    private void clearDefaultPriority(UUID projectId) {
        projectCardPriorityRepository.findByProjectIdOrderByPositionAsc(projectId)
                .forEach(priority -> priority.setDefaultPriority(false));
    }

    private Integer nextPosition(UUID projectId) {
        return projectCardPriorityRepository.findTopByProjectIdOrderByPositionDesc(projectId)
                .map(priority -> priority.getPosition() + 1)
                .orElse(1);
    }

    private void validateCompleteOrder(List<ProjectCardPriority> priorities, List<UUID> priorityIds) {
        var currentIds = priorities.stream().map(ProjectCardPriority::getId).toList();
        var uniqueIds = new HashSet<>(priorityIds);

        if (priorityIds.size() != currentIds.size() || uniqueIds.size() != currentIds.size() || !uniqueIds.containsAll(currentIds)) {
            throw new ConflictException("A lista enviada para reordenação é inválida.");
        }
    }

    private String normalizeName(String name) {
        return name.trim();
    }

    private String normalizeColor(String color) {
        return color.trim().toLowerCase();
    }
}
