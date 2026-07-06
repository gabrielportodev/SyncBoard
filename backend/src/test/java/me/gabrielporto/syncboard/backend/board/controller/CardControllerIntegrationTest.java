package me.gabrielporto.syncboard.backend.board.controller;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import me.gabrielporto.syncboard.backend.auth.security.JwtAuthenticationFilter;
import me.gabrielporto.syncboard.backend.board.dto.CardOptionResponse;
import me.gabrielporto.syncboard.backend.board.dto.CardResponse;
import me.gabrielporto.syncboard.backend.board.dto.CardUserResponse;
import me.gabrielporto.syncboard.backend.board.service.CardService;
import me.gabrielporto.syncboard.backend.shared.dto.ErrorResponse;
import me.gabrielporto.syncboard.backend.shared.exception.ApiExceptionHandler;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CardController.class, excludeFilters = {
    @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class)
})
@Import({ApiExceptionHandler.class, CardControllerIntegrationTest.TestSecurityConfig.class})
class CardControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardService cardService;

    @Test
    @WithMockUser
    void shouldCreateCardWhenAuthenticatedMember() throws Exception {
        var projectId = UUID.randomUUID();
        var columnId = UUID.randomUUID();
        var priorityId = UUID.randomUUID();
        var response = createCardResponse(projectId, columnId);

        when(cardService.create(eq(projectId), eq(columnId), any())).thenReturn(response);

        mockMvc.perform(post("/api/projects/{projectId}/columns/{columnId}/cards", projectId, columnId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "title": "Criar tela de login",
                          "priorityId": "%s"
                        }
                        """.formatted(priorityId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(response.id().toString())))
                .andExpect(jsonPath("$.title", is("Criar tela de login")))
                .andExpect(jsonPath("$.priority.id", is(response.priority().id().toString())))
                .andExpect(jsonPath("$.priority.name", is("Alta")));
    }

    @Test
    void shouldReturnUnauthorizedWhenListCardsHasNoToken() throws Exception {
        mockMvc.perform(get("/api/projects/{projectId}/cards", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Você precisa estar autenticado para acessar este recurso.")));
    }

    @Test
    @WithMockUser
    void shouldListCardsByColumn() throws Exception {
        var projectId = UUID.randomUUID();
        var columnId = UUID.randomUUID();

        when(cardService.listByColumn(projectId, columnId)).thenReturn(List.of(createCardResponse(projectId, columnId)));

        mockMvc.perform(get("/api/projects/{projectId}/columns/{columnId}/cards", projectId, columnId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].columnId", is(columnId.toString())));
    }

    @Test
    @WithMockUser
    void shouldMoveCard() throws Exception {
        var projectId = UUID.randomUUID();
        var cardId = UUID.randomUUID();
        var targetColumnId = UUID.randomUUID();
        var response = createCardResponse(projectId, targetColumnId);

        when(cardService.move(eq(projectId), eq(cardId), any())).thenReturn(response);

        mockMvc.perform(patch("/api/projects/{projectId}/cards/{cardId}/move", projectId, cardId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "targetColumnId": "%s",
                          "targetPosition": 1
                        }
                        """.formatted(targetColumnId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.columnId", is(targetColumnId.toString())));
    }

    @Test
    @WithMockUser
    void shouldReturnConflictWhenAssigneeIsOutsideProject() throws Exception {
        var projectId = UUID.randomUUID();
        var columnId = UUID.randomUUID();

        when(cardService.create(eq(projectId), eq(columnId), any()))
                .thenThrow(new ConflictException("O responsável informado não é membro deste projeto."));

        mockMvc.perform(post("/api/projects/{projectId}/columns/{columnId}/cards", projectId, columnId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "title": "Criar tela de login",
                          "assigneeId": "11111111-1111-1111-1111-111111111111"
                        }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("O responsável informado não é membro deste projeto.")));
    }

    @Test
    @WithMockUser
    void shouldReturnForbiddenWhenUserCannotAccessProjectCards() throws Exception {
        var projectId = UUID.randomUUID();

        when(cardService.listByProject(projectId))
                .thenThrow(new AccessDeniedException("Você não tem permissão para acessar este projeto."));

        mockMvc.perform(get("/api/projects/{projectId}/cards", projectId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Você não tem permissão para acessar este projeto.")));
    }

    @Test
    @WithMockUser
    void shouldDeleteCard() throws Exception {
        var projectId = UUID.randomUUID();
        var cardId = UUID.randomUUID();

        mockMvc.perform(delete("/api/projects/{projectId}/cards/{cardId}", projectId, cardId))
                .andExpect(status().isNoContent());
    }

    private CardResponse createCardResponse(UUID projectId, UUID columnId) {
        var user = new CardUserResponse(UUID.randomUUID(), "Gabriel Porto", "gabriel@email.com");
        var category = new CardOptionResponse(UUID.randomUUID(), "Feature", "#2563eb");
        var priority = new CardOptionResponse(UUID.randomUUID(), "Alta", "#f97316");

        return new CardResponse(
                UUID.randomUUID(),
                projectId,
                columnId,
                "Criar tela de login",
                "Implementar formulário.",
                null,
                category,
                priority,
                LocalDate.parse("2026-07-10"),
                1,
                user,
                Instant.parse("2026-07-05T12:00:00Z"),
                Instant.parse("2026-07-05T12:00:00Z")
        );
    }

    @TestConfiguration
    static class TestSecurityConfig {

        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper objectMapper) throws Exception {
            return http
                    .csrf(csrf -> csrf.disable())
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(requests -> requests.anyRequest().authenticated())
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
