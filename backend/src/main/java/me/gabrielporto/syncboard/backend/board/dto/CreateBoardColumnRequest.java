package me.gabrielporto.syncboard.backend.board.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBoardColumnRequest(
        @NotBlank(message = "O nome da coluna é obrigatório.")
        @Size(min = 2, max = 80, message = "O nome da coluna deve ter entre 2 e 80 caracteres.")
        String name
        ) {

}
