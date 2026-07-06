package me.gabrielporto.syncboard.backend.board.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;

public record ReorderCardCategoriesRequest(
        @NotEmpty(message = "A lista de categorias é obrigatória.")
        List<UUID> categoryIds
        ) {

}
