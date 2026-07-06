package me.gabrielporto.syncboard.backend.board.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProjectCardCategoryRequest(
        @NotBlank(message = "O nome da categoria é obrigatório.")
        @Size(min = 2, max = 40, message = "O nome da categoria deve ter entre 2 e 40 caracteres.")
        String name,
        @NotBlank(message = "A cor da categoria é obrigatória.")
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "A cor da categoria deve estar no formato hexadecimal #RRGGBB.")
        String color,
        @NotNull(message = "O status da categoria é obrigatório.")
        Boolean active
        ) {

}
