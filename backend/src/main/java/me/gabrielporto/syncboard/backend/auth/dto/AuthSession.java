package me.gabrielporto.syncboard.backend.auth.dto;

public record AuthSession(String accessToken, AuthResponse response) {

}
