package me.gabrielporto.syncboard.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LoginResponse(String message, @JsonProperty("access_token")
        String accessToken, UserResponse user) {

}
