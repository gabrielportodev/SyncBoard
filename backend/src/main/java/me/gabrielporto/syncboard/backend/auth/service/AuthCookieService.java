package me.gabrielporto.syncboard.backend.auth.service;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.config.AuthCookieProperties;
import me.gabrielporto.syncboard.backend.auth.config.JwtProperties;

@Service
@RequiredArgsConstructor
public class AuthCookieService {

    private final AuthCookieProperties authCookieProperties;
    private final JwtProperties jwtProperties;

    public ResponseCookie createAuthenticationCookie(String token) {
        return ResponseCookie.from(authCookieProperties.getCookieName(), token)
                .httpOnly(true)
                .secure(authCookieProperties.isCookieSecure())
                .sameSite(authCookieProperties.getCookieSameSite())
                .path(authCookieProperties.getCookiePath())
                .maxAge(Duration.ofMinutes(jwtProperties.getExpirationMinutes()))
                .build();
    }

    public ResponseCookie createRemovalCookie() {
        return ResponseCookie.from(authCookieProperties.getCookieName(), "")
                .httpOnly(true)
                .secure(authCookieProperties.isCookieSecure())
                .sameSite(authCookieProperties.getCookieSameSite())
                .path(authCookieProperties.getCookiePath())
                .maxAge(Duration.ZERO)
                .build();
    }

    public Optional<String> extractToken(HttpServletRequest request) {
        var cookies = request.getCookies();

        if (cookies == null) {
            return Optional.empty();
        }

        return Arrays.stream(cookies)
                .filter(cookie -> authCookieProperties.getCookieName().equals(cookie.getName()))
                .map(cookie -> cookie.getValue())
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }
}
