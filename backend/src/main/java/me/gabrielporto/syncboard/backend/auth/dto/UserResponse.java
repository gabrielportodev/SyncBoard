package me.gabrielporto.syncboard.backend.auth.dto;

import java.util.UUID;

import me.gabrielporto.syncboard.backend.user.domain.User;

public record UserResponse(UUID id, String name, String email) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }
}
