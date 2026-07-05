package me.gabrielporto.syncboard.backend.board.dto;

import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MoveCardRequest(
        @NotNull(message = "A coluna de destino é obrigatória.")
        UUID targetColumnId,
        @NotNull(message = "A posição de destino é obrigatória.")
        @Min(value = 1, message = "A posição informada é inválida.")
        Integer targetPosition
        ) {

}
