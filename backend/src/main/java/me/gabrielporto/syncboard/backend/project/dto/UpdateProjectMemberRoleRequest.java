package me.gabrielporto.syncboard.backend.project.dto;

import jakarta.validation.constraints.NotNull;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;

public record UpdateProjectMemberRoleRequest(
        @NotNull(message = "Informe o papel do membro.")
        ProjectRole role
        ) {

}
