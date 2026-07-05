package me.gabrielporto.syncboard.backend.auth.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import jakarta.servlet.http.Cookie;
import me.gabrielporto.syncboard.backend.auth.config.AuthCookieProperties;
import me.gabrielporto.syncboard.backend.auth.config.JwtProperties;

class AuthCookieServiceTest {

    private AuthCookieService authCookieService;

    @BeforeEach
    void setUp() {
        var authCookieProperties = new AuthCookieProperties();
        authCookieProperties.setCookieName("syncboard_access_token");
        authCookieProperties.setCookiePath("/");
        authCookieProperties.setCookieSameSite("Lax");
        authCookieProperties.setCookieSecure(false);

        var jwtProperties = new JwtProperties();
        jwtProperties.setSecret("secret");
        jwtProperties.setExpirationMinutes(120);

        authCookieService = new AuthCookieService(authCookieProperties, jwtProperties);
    }

    @Test
    void shouldCreateAuthenticationCookie() {
        var cookie = authCookieService.createAuthenticationCookie("token");

        assertThat(cookie.getName()).isEqualTo("syncboard_access_token");
        assertThat(cookie.getValue()).isEqualTo("token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isFalse();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getPath()).isEqualTo("/");
        assertThat(cookie.getMaxAge().toMinutes()).isEqualTo(120);
    }

    @Test
    void shouldCreateRemovalCookie() {
        var cookie = authCookieService.createRemovalCookie();

        assertThat(cookie.getName()).isEqualTo("syncboard_access_token");
        assertThat(cookie.getValue()).isEmpty();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getMaxAge().isZero()).isTrue();
    }

    @Test
    void shouldExtractTokenFromRequestCookie() {
        var request = new MockHttpServletRequest();
        request.setCookies(new Cookie("syncboard_access_token", "token"));

        var token = authCookieService.extractToken(request);

        assertThat(token).contains("token");
    }

    @Test
    void shouldReturnEmptyWhenCookieDoesNotExist() {
        var request = new MockHttpServletRequest();

        var token = authCookieService.extractToken(request);

        assertThat(token).isEmpty();
    }
}
