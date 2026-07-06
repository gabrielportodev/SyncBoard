package me.gabrielporto.syncboard.backend.board.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;
import me.gabrielporto.syncboard.backend.board.dto.CreateProjectCardCategoryRequest;
import me.gabrielporto.syncboard.backend.board.dto.ProjectCardCategoryResponse;
import me.gabrielporto.syncboard.backend.board.dto.ReorderCardCategoriesRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateProjectCardCategoryRequest;
import me.gabrielporto.syncboard.backend.board.repository.ProjectCardCategoryRepository;
import me.gabrielporto.syncboard.backend.project.domain.Project;
import me.gabrielporto.syncboard.backend.project.repository.ProjectRepository;
import me.gabrielporto.syncboard.backend.project.service.ProjectPermissionService;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.NotFoundException;

@Service
@RequiredArgsConstructor
public class ProjectCardCategoryService {

    private final ProjectCardCategoryRepository projectCardCategoryRepository;
    private final ProjectRepository projectRepository;
    private final CurrentUserService currentUserService;
    private final ProjectPermissionService projectPermissionService;

    @Transactional
    public ProjectCardCategoryResponse create(UUID projectId, CreateProjectCardCategoryRequest request) {
        var currentUser = currentUserService.getCurrentUser();
        var project = getProject(projectId);

        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var name = normalizeName(request.name());
        ensureNameAvailable(projectId, name);

        var category = new ProjectCardCategory();
        category.setProject(project);
        category.setName(name);
        category.setColor(normalizeColor(request.color()));
        category.setPosition(nextPosition(projectId));
        category.setActive(true);

        return ProjectCardCategoryResponse.from(projectCardCategoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<ProjectCardCategoryResponse> listByProject(UUID projectId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireMember(projectId, currentUser);

        return projectCardCategoryRepository.findByProjectIdAndActiveTrueOrderByPositionAsc(projectId)
                .stream()
                .map(ProjectCardCategoryResponse::from)
                .toList();
    }

    @Transactional
    public ProjectCardCategoryResponse update(UUID projectId, UUID categoryId, UpdateProjectCardCategoryRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var category = getCategory(projectId, categoryId);
        var name = normalizeName(request.name());
        if (request.active() && projectCardCategoryRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrueAndIdNot(projectId, name, categoryId)) {
            throw new ConflictException("Já existe uma categoria com este nome neste projeto.");
        }

        category.setName(name);
        category.setColor(normalizeColor(request.color()));
        category.setActive(request.active());

        return ProjectCardCategoryResponse.from(category);
    }

    @Transactional
    public List<ProjectCardCategoryResponse> reorder(UUID projectId, ReorderCardCategoriesRequest request) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var categories = projectCardCategoryRepository.findByProjectIdAndActiveTrueOrderByPositionAsc(projectId);
        validateCompleteOrder(categories, request.categoryIds());

        for (var index = 0; index < request.categoryIds().size(); index++) {
            var categoryId = request.categoryIds().get(index);
            var position = index + 1;
            categories.stream()
                    .filter(category -> category.getId().equals(categoryId))
                    .findFirst()
                    .ifPresent(category -> category.setPosition(position));
        }

        return categories.stream()
                .sorted(Comparator.comparing(ProjectCardCategory::getPosition))
                .map(ProjectCardCategoryResponse::from)
                .toList();
    }

    @Transactional
    public void delete(UUID projectId, UUID categoryId) {
        var currentUser = currentUserService.getCurrentUser();

        ensureProjectExists(projectId);
        projectPermissionService.requireCanEditProject(projectId, currentUser);

        var category = getCategory(projectId, categoryId);
        category.setActive(false);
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

    private ProjectCardCategory getCategory(UUID projectId, UUID categoryId) {
        return projectCardCategoryRepository.findByIdAndProjectId(categoryId, projectId)
                .orElseThrow(() -> new NotFoundException("Categoria não encontrada neste projeto."));
    }

    private void ensureNameAvailable(UUID projectId, String name) {
        if (projectCardCategoryRepository.existsByProjectIdAndNameIgnoreCaseAndActiveTrue(projectId, name)) {
            throw new ConflictException("Já existe uma categoria com este nome neste projeto.");
        }
    }

    private Integer nextPosition(UUID projectId) {
        return projectCardCategoryRepository.findTopByProjectIdOrderByPositionDesc(projectId)
                .map(category -> category.getPosition() + 1)
                .orElse(1);
    }

    private void validateCompleteOrder(List<ProjectCardCategory> categories, List<UUID> categoryIds) {
        var currentIds = categories.stream().map(ProjectCardCategory::getId).toList();
        var uniqueIds = new HashSet<>(categoryIds);

        if (categoryIds.size() != currentIds.size() || uniqueIds.size() != currentIds.size() || !uniqueIds.containsAll(currentIds)) {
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
