package me.gabrielporto.syncboard.backend.board.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;

public record ReorderBoardColumnsRequest(
        @NotEmpty(message = "A lista de colunas é obrigatória.")
        List<UUID> columnIds
        ) {

}
