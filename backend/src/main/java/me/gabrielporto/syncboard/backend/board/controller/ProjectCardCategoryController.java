package me.gabrielporto.syncboard.backend.board.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.board.dto.CreateProjectCardCategoryRequest;
import me.gabrielporto.syncboard.backend.board.dto.ProjectCardCategoryResponse;
import me.gabrielporto.syncboard.backend.board.dto.ReorderCardCategoriesRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateProjectCardCategoryRequest;
import me.gabrielporto.syncboard.backend.board.service.ProjectCardCategoryService;

@RestController
@RequestMapping("/api/projects/{projectId}/card-categories")
@RequiredArgsConstructor
public class ProjectCardCategoryController {

    private final ProjectCardCategoryService projectCardCategoryService;

    @PostMapping
    public ResponseEntity<ProjectCardCategoryResponse> create(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateProjectCardCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectCardCategoryService.create(projectId, request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectCardCategoryResponse>> listByProject(@PathVariable UUID projectId) {
        return ResponseEntity.ok(projectCardCategoryService.listByProject(projectId));
    }

    @PutMapping("/{categoryId}")
    public ResponseEntity<ProjectCardCategoryResponse> update(
            @PathVariable UUID projectId,
            @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateProjectCardCategoryRequest request) {
        return ResponseEntity.ok(projectCardCategoryService.update(projectId, categoryId, request));
    }

    @PatchMapping("/reorder")
    public ResponseEntity<List<ProjectCardCategoryResponse>> reorder(
            @PathVariable UUID projectId,
            @Valid @RequestBody ReorderCardCategoriesRequest request) {
        return ResponseEntity.ok(projectCardCategoryService.reorder(projectId, request));
    }

    @DeleteMapping("/{categoryId}")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId, @PathVariable UUID categoryId) {
        projectCardCategoryService.delete(projectId, categoryId);

        return ResponseEntity.noContent().build();
    }
}
