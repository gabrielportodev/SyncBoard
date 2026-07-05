package me.gabrielporto.syncboard.backend.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @NotBlank(message = "Informe o nome do projeto.")
        @Size(min = 3, max = 120, message = "O nome do projeto deve ter entre 3 e 120 caracteres.")
        String name,
        @Size(max = 1000, message = "A descrição deve ter no máximo 1000 caracteres.")
        String description
        ) {

}
