package me.gabrielporto.syncboard.backend.board.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;

public record ReorderCardsRequest(
        @NotEmpty(message = "A lista de cards é obrigatória.")
        List<UUID> cardIds
        ) {

}
