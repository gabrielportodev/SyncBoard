package me.gabrielporto.syncboard.backend.board.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;

public record ReorderCardPrioritiesRequest(
        @NotEmpty(message = "A lista de prioridades é obrigatória.")
        List<UUID> priorityIds
        ) {

}
