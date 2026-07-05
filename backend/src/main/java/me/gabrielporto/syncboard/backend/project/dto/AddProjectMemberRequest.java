package me.gabrielporto.syncboard.backend.project.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;

public record AddProjectMemberRequest(
        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        String email,
        @NotNull(message = "Informe o papel do membro.")
        ProjectRole role
        ) {

}
