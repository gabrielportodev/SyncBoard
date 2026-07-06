package me.gabrielporto.syncboard.backend.board.dto;

import java.util.UUID;

import me.gabrielporto.syncboard.backend.board.domain.ProjectCardCategory;
import me.gabrielporto.syncboard.backend.board.domain.ProjectCardPriority;

public record CardOptionResponse(
        UUID id,
        String name,
        String color
        ) {

    public static CardOptionResponse from(ProjectCardCategory category) {
        if (category == null) {
            return null;
        }

        return new CardOptionResponse(category.getId(), category.getName(), category.getColor());
    }

    public static CardOptionResponse from(ProjectCardPriority priority) {
        if (priority == null) {
            return null;
        }

        return new CardOptionResponse(priority.getId(), priority.getName(), priority.getColor());
    }
}
