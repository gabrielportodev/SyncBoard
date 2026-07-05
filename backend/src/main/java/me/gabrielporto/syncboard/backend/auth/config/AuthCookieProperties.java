package me.gabrielporto.syncboard.backend.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Component
@ConfigurationProperties(prefix = "app.auth")
@Validated
@Getter
@Setter
public class AuthCookieProperties {

    @NotBlank(message = "Informe o nome do cookie de autenticação.")
    private String cookieName = "syncboard_access_token";

    private boolean cookieSecure;

    @NotBlank(message = "Informe a política SameSite do cookie de autenticação.")
    private String cookieSameSite = "Lax";

    @NotBlank(message = "Informe o path do cookie de autenticação.")
    private String cookiePath = "/";
}
