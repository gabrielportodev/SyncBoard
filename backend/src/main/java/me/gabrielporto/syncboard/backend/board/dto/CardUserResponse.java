package me.gabrielporto.syncboard.backend.board.dto;

import java.util.UUID;

import me.gabrielporto.syncboard.backend.user.domain.User;

public record CardUserResponse(
        UUID id,
        String name,
        String email
        ) {

    public static CardUserResponse from(User user) {
        if (user == null) {
            return null;
        }

        return new CardUserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
