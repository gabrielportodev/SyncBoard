package me.gabrielporto.syncboard.backend.auth.controller;

import static org.hamcrest.Matchers.is;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import me.gabrielporto.syncboard.backend.auth.security.JwtAuthenticationFilter;
import me.gabrielporto.syncboard.backend.auth.service.AuthCookieService;
import me.gabrielporto.syncboard.backend.auth.service.AuthService;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;
import me.gabrielporto.syncboard.backend.shared.dto.ErrorResponse;
import me.gabrielporto.syncboard.backend.shared.exception.ApiExceptionHandler;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class, excludeFilters = {
    @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class)
})
@AutoConfigureMockMvc
@Import({ApiExceptionHandler.class, AuthControllerErrorIntegrationTest.TestSecurityConfig.class})
class AuthControllerErrorIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private AuthCookieService authCookieService;

    @MockBean
    private CurrentUserService currentUserService;

    @Test
    void shouldReturnBadRequestWhenLoginBodyIsMissing() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("O corpo da requisição está ausente ou inválido.")));
    }

    @Test
    void shouldReturnBadRequestWhenLoginJsonIsInvalid() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                                {
                                  "email": "user@email.com",
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("O corpo da requisição está ausente ou inválido.")));
    }

    @Test
    @WithMockUser
    void shouldReturnMethodNotAllowedWhenMeUsesPost() throws Exception {
        mockMvc.perform(post("/api/auth/me"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message", is("O método POST não é permitido para este recurso.")));
    }

    @Test
    void shouldReturnUnauthorizedWhenMeHasNoToken() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Você precisa estar autenticado para acessar este recurso.")));
    }

    @TestConfiguration
    static class TestSecurityConfig {

        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper objectMapper) throws Exception {
            return http
                    .csrf(csrf -> csrf.disable())
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(requests -> requests
                    .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                    .anyRequest().authenticated()
                    )
                    .exceptionHandling(exceptions -> exceptions
                    .authenticationEntryPoint((request, response, exception) -> {
                        response.setStatus(401);
                        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                        response.setCharacterEncoding("UTF-8");
                        objectMapper.writeValue(response.getWriter(), new ErrorResponse("Você precisa estar autenticado para acessar este recurso.", null));
                    })
                    )
                    .build();
        }
    }
}
