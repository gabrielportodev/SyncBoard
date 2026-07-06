package me.gabrielporto.syncboard.backend.board.dto;

import java.time.Instant;
import java.util.UUID;

import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;

public record ProjectCardPriorityResponse(
        UUID id,
        UUID projectId,
        String name,
        String color,
        Integer position,
        Boolean defaultPriority,
        Boolean active,
        Instant createdAt,
        Instant updatedAt
        ) {

    public static ProjectCardPriorityResponse from(ProjectCardPriority priority) {
        return new ProjectCardPriorityResponse(
                priority.getId(),
                priority.getProject().getId(),
                priority.getName(),
                priority.getColor(),
                priority.getPosition(),
                priority.getDefaultPriority(),
                priority.getActive(),
                priority.getCreatedAt(),
                priority.getUpdatedAt()
        );
    }
}
