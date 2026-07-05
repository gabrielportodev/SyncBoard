package me.gabrielporto.syncboard.backend.board.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import me.gabrielporto.syncboard.backend.board.domain.Card;
import me.gabrielporto.syncboard.backend.board.domain.CardCategory;
import me.gabrielporto.syncboard.backend.board.domain.CardPriority;

public record CardResponse(
        UUID id,
        UUID projectId,
        UUID columnId,
        String title,
        String description,
        CardUserResponse assignee,
        CardCategory category,
        String categoryLabel,
        CardPriority priority,
        String priorityLabel,
        LocalDate dueDate,
        Integer position,
        CardUserResponse createdBy,
        Instant createdAt,
        Instant updatedAt
        ) {

    public static CardResponse from(Card card) {
        return new CardResponse(
                card.getId(),
                card.getProject().getId(),
                card.getColumn().getId(),
                card.getTitle(),
                card.getDescription(),
                CardUserResponse.from(card.getAssignee()),
                card.getCategory(),
                card.getCategory() == null ? null : card.getCategory().getLabel(),
                card.getPriority(),
                card.getPriority().getLabel(),
                card.getDueDate(),
                card.getPosition(),
                CardUserResponse.from(card.getCreatedBy()),
                card.getCreatedAt(),
                card.getUpdatedAt()
        );
    }
}
