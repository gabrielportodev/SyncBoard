package me.gabrielporto.syncboard.backend.board.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProjectCardPriorityRequest(
        @NotBlank(message = "O nome da prioridade é obrigatório.")
        @Size(min = 2, max = 40, message = "O nome da prioridade deve ter entre 2 e 40 caracteres.")
        String name,
        @NotBlank(message = "A cor da prioridade é obrigatória.")
        @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "A cor da prioridade deve estar no formato hexadecimal #RRGGBB.")
        String color,
        @NotNull(message = "A prioridade padrão deve ser informada.")
        Boolean defaultPriority,
        @NotNull(message = "O status da prioridade é obrigatório.")
        Boolean active
        ) {

}
