package me.gabrielporto.syncboard.backend.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Component
@ConfigurationProperties(prefix = "app.jwt")
@Validated
@Getter
@Setter
public class JwtProperties {

    @NotBlank(message = "Informe o segredo do JWT.")
    private String secret;

    @Positive(message = "O tempo de expiração do JWT deve ser maior que zero.")
    private long expirationMinutes;
}
