package me.gabrielporto.syncboard.backend.auth.service;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import me.gabrielporto.syncboard.backend.auth.config.JwtProperties;
import me.gabrielporto.syncboard.backend.shared.exception.UnauthorizedException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import me.gabrielporto.syncboard.backend.user.domain.UserRole;

class JwtServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldGenerateAndValidateToken() {
        var jwtService = new JwtService(objectMapper, createJwtProperties("test-secret", 120));
        var user = createUser();

        var token = jwtService.generateToken(user);

        jwtService.validateToken(token);
        assertThat(jwtService.extractEmail(token)).isEqualTo("user@email.com");
        assertThat(jwtService.extractUserId(token)).isEqualTo(user.getId());
    }

    @Test
    void shouldRejectInvalidToken() {
        var jwtService = new JwtService(objectMapper, createJwtProperties("test-secret", 120));

        assertThatThrownBy(() -> jwtService.validateToken("invalid-token"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Token de autenticação inválido.");
    }

    @Test
    void shouldRejectExpiredToken() {
        var jwtService = new JwtService(objectMapper, createJwtProperties("test-secret", -1));
        var token = jwtService.generateToken(createUser());

        assertThatThrownBy(() -> jwtService.validateToken(token))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Token de autenticação expirado.");
    }

    private User createUser() {
        var user = new User();
        user.setId(UUID.randomUUID());
        user.setName("User Test");
        user.setEmail("user@email.com");
        user.setPassword("password");
        user.setRole(UserRole.USER);
        return user;
    }

    private JwtProperties createJwtProperties(String secret, long expirationMinutes) {
        var properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setExpirationMinutes(expirationMinutes);
        return properties;
    }
}
