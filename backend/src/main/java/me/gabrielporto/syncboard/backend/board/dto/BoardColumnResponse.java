package me.gabrielporto.syncboard.backend.board.dto;

import java.time.Instant;
import java.util.UUID;

import me.gabrielporto.syncboard.backend.board.domain.BoardColumn;

public record BoardColumnResponse(
        UUID id,
        UUID projectId,
        String name,
        Integer position,
        Instant createdAt,
        Instant updatedAt
        ) {

    public static BoardColumnResponse from(BoardColumn column) {
        return new BoardColumnResponse(
                column.getId(),
                column.getProject().getId(),
                column.getName(),
                column.getPosition(),
                column.getCreatedAt(),
                column.getUpdatedAt()
        );
    }
}
