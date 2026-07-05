package me.gabrielporto.syncboard.backend.project.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.project.dto.AddProjectMemberRequest;
import me.gabrielporto.syncboard.backend.project.dto.ProjectMemberResponse;
import me.gabrielporto.syncboard.backend.project.dto.UpdateProjectMemberRoleRequest;
import me.gabrielporto.syncboard.backend.project.service.ProjectMemberService;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
@RequiredArgsConstructor
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    @PostMapping
    public ResponseEntity<ProjectMemberResponse> addMember(@PathVariable UUID projectId, @Valid @RequestBody AddProjectMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectMemberService.addMember(projectId, request));
    }

    @GetMapping
    public ResponseEntity<List<ProjectMemberResponse>> listMembers(@PathVariable UUID projectId) {
        return ResponseEntity.ok(projectMemberService.listMembers(projectId));
    }

    @PatchMapping("/{memberId}/role")
    public ResponseEntity<ProjectMemberResponse> updateRole(
            @PathVariable UUID projectId,
            @PathVariable UUID memberId,
            @Valid @RequestBody UpdateProjectMemberRoleRequest request
    ) {
        return ResponseEntity.ok(projectMemberService.updateRole(projectId, memberId, request));
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<Void> removeMember(@PathVariable UUID projectId, @PathVariable UUID memberId) {
        projectMemberService.removeMember(projectId, memberId);

        return ResponseEntity.noContent().build();
    }
}
