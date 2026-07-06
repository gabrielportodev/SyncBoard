package me.gabrielporto.syncboard.backend.board.dto;

import java.time.Instant;
import java.util.UUID;

import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;

public record ProjectCardCategoryResponse(
        UUID id,
        UUID projectId,
        String name,
        String color,
        Integer position,
        Boolean active,
        Instant createdAt,
        Instant updatedAt
        ) {

    public static ProjectCardCategoryResponse from(ProjectCardCategory category) {
        return new ProjectCardCategoryResponse(
                category.getId(),
                category.getProject().getId(),
                category.getName(),
                category.getColor(),
                category.getPosition(),
                category.getActive(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}
