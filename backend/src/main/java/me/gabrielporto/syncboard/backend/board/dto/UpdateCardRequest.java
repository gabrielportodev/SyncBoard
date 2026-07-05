package me.gabrielporto.syncboard.backend.board.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import me.gabrielporto.syncboard.backend.board.domain.CardCategory;
import me.gabrielporto.syncboard.backend.board.domain.CardPriority;

public record UpdateCardRequest(
        @NotBlank(message = "O título do card é obrigatório.")
        @Size(min = 3, max = 160, message = "O título do card deve ter entre 3 e 160 caracteres.")
        String title,
        @Size(max = 3000, message = "A descrição do card deve ter no máximo 3000 caracteres.")
        String description,
        UUID assigneeId,
        CardCategory category,
        @NotNull(message = "A prioridade do card é obrigatória.")
        CardPriority priority,
        LocalDate dueDate
        ) {

}
