package me.gabrielporto.syncboard.backend.auth.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.test.web.servlet.MockMvc;

import me.gabrielporto.syncboard.backend.auth.dto.AuthResponse;
import me.gabrielporto.syncboard.backend.auth.dto.AuthSession;
import me.gabrielporto.syncboard.backend.auth.dto.UserResponse;
import me.gabrielporto.syncboard.backend.auth.security.JwtAuthenticationFilter;
import me.gabrielporto.syncboard.backend.auth.service.AuthCookieService;
import me.gabrielporto.syncboard.backend.auth.service.AuthService;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;

@WebMvcTest(controllers = AuthController.class, excludeFilters = {
    @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class)
})
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerCookieIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private AuthCookieService authCookieService;

    @MockBean
    private CurrentUserService currentUserService;

    @Test
    void shouldLoginWithHttpOnlyCookie() throws Exception {
        var session = createSession("Login realizado com sucesso.");
        var cookie = createAuthenticationCookie();

        when(authService.login(any())).thenReturn(session);
        when(authCookieService.createAuthenticationCookie("token")).thenReturn(cookie);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "gabriel@email.com",
                          "password": "Senha123"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("syncboard_access_token=token")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(jsonPath("$.message", is("Login realizado com sucesso.")))
                .andExpect(jsonPath("$.access_token").doesNotExist());
    }

    @Test
    void shouldRegisterWithHttpOnlyCookie() throws Exception {
        var session = createSession("Usuário cadastrado com sucesso.");
        var cookie = createAuthenticationCookie();

        when(authService.register(any())).thenReturn(session);
        when(authCookieService.createAuthenticationCookie("token")).thenReturn(cookie);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Gabriel Porto",
                          "email": "gabriel@email.com",
                          "password": "Senha123",
                          "confirmPassword": "Senha123"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("syncboard_access_token=token")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(jsonPath("$.message", is("Usuário cadastrado com sucesso.")))
                .andExpect(jsonPath("$.access_token").doesNotExist());
    }

    @Test
    void shouldLogoutRemovingCookie() throws Exception {
        var cookie = ResponseCookie.from("syncboard_access_token", "")
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();

        when(authCookieService.createRemovalCookie()).thenReturn(cookie);

        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("syncboard_access_token=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")));
    }

    private AuthSession createSession(String message) {
        var user = new UserResponse(UUID.randomUUID(), "Gabriel Porto", "gabriel@email.com");
        var response = new AuthResponse(message, user);

        return new AuthSession("token", response);
    }

    private ResponseCookie createAuthenticationCookie() {
        return ResponseCookie.from("syncboard_access_token", "token")
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(7200)
                .build();
    }
}
