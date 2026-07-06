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
import me.gabrielporto.syncboard.backend.board.dto.CreateProjectCardPriorityRequest;
import me.gabrielporto.syncboard.backend.board.dto.ProjectCardPriorityResponse;
import me.gabrielporto.syncboard.backend.board.dto.ReorderCardPrioritiesRequest;
import me.gabrielporto.syncboard.backend.board.dto.UpdateProjectCardPriorityRequest;
import me.gabrielporto.syncboard.backend.board.service.ProjectCardPriorityService;

@RestController
@RequestMapping("/api/projects/{projectId}/card-priorities")
@RequiredArgsConstructor
public class ProjectCardPriorityController {

    private final ProjectCardPriorityService projectCardPriorityService;

    @PostMapping
    public ResponseEntity<ProjectCardPriorityResponse> create(
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateProjectCardPriorityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectCardPriorityService.create(projectId, request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectCardPriorityResponse>> listByProject(@PathVariable UUID projectId) {
        return ResponseEntity.ok(projectCardPriorityService.listByProject(projectId));
    }

    @PutMapping("/{priorityId}")
    public ResponseEntity<ProjectCardPriorityResponse> update(
            @PathVariable UUID projectId,
            @PathVariable UUID priorityId,
            @Valid @RequestBody UpdateProjectCardPriorityRequest request) {
        return ResponseEntity.ok(projectCardPriorityService.update(projectId, priorityId, request));
    }

    @PatchMapping("/reorder")
    public ResponseEntity<List<ProjectCardPriorityResponse>> reorder(
            @PathVariable UUID projectId,
            @Valid @RequestBody ReorderCardPrioritiesRequest request) {
        return ResponseEntity.ok(projectCardPriorityService.reorder(projectId, request));
    }

    @DeleteMapping("/{priorityId}")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId, @PathVariable UUID priorityId) {
        projectCardPriorityService.delete(projectId, priorityId);

        return ResponseEntity.noContent().build();
    }
}
