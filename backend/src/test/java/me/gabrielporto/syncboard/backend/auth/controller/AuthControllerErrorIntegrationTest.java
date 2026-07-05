package me.gabrielporto.syncboard.backend.auth.controller;

import static org.hamcrest.Matchers.is;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerErrorIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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
}
