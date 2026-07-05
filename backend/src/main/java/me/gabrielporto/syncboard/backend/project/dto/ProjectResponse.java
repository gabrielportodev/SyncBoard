package me.gabrielporto.syncboard.backend.project.dto;

import java.time.Instant;
import java.util.UUID;

import me.gabrielporto.syncboard.backend.project.domain.Project;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;

public record ProjectResponse(
        UUID id,
        String name,
        String description,
        UUID ownerId,
        String ownerName,
        ProjectRole currentUserRole,
        Instant createdAt,
        Instant updatedAt
        ) {

    public static ProjectResponse from(Project project, ProjectRole currentUserRole) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getOwner().getId(),
                project.getOwner().getName(),
                currentUserRole,
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
