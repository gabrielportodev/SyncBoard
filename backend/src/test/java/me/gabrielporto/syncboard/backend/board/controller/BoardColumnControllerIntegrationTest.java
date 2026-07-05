package me.gabrielporto.syncboard.backend.board.controller;

import java.time.Instant;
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
import me.gabrielporto.syncboard.backend.board.dto.BoardColumnResponse;
import me.gabrielporto.syncboard.backend.board.service.BoardColumnService;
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

@WebMvcTest(controllers = BoardColumnController.class, excludeFilters = {
    @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class)
})
@Import({ApiExceptionHandler.class, BoardColumnControllerIntegrationTest.TestSecurityConfig.class})
class BoardColumnControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BoardColumnService boardColumnService;

    @Test
    @WithMockUser
    void shouldCreateColumnWhenAuthenticated() throws Exception {
        var projectId = UUID.randomUUID();
        var response = createColumnResponse(projectId, "Backlog", 1);

        when(boardColumnService.create(eq(projectId), any())).thenReturn(response);

        mockMvc.perform(post("/api/projects/{projectId}/columns", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Backlog"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(response.id().toString())))
                .andExpect(jsonPath("$.name", is("Backlog")))
                .andExpect(jsonPath("$.position", is(1)));
    }

    @Test
    void shouldReturnUnauthorizedWhenListColumnsHasNoToken() throws Exception {
        mockMvc.perform(get("/api/projects/{projectId}/columns", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Você precisa estar autenticado para acessar este recurso.")));
    }

    @Test
    @WithMockUser
    void shouldListColumns() throws Exception {
        var projectId = UUID.randomUUID();

        when(boardColumnService.listByProject(projectId)).thenReturn(List.of(
                createColumnResponse(projectId, "Backlog", 1),
                createColumnResponse(projectId, "Done", 2)
        ));

        mockMvc.perform(get("/api/projects/{projectId}/columns", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name", is("Backlog")))
                .andExpect(jsonPath("$[1].position", is(2)));
    }

    @Test
    @WithMockUser
    void shouldReturnForbiddenWhenMemberTriesToCreateColumn() throws Exception {
        var projectId = UUID.randomUUID();

        when(boardColumnService.create(eq(projectId), any()))
                .thenThrow(new AccessDeniedException("Você não tem permissão para gerenciar colunas neste projeto."));

        mockMvc.perform(post("/api/projects/{projectId}/columns", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Backlog"
                        }
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Você não tem permissão para gerenciar colunas neste projeto.")));
    }

    @Test
    @WithMockUser
    void shouldReturnConflictWhenDeletingColumnWithCards() throws Exception {
        var projectId = UUID.randomUUID();
        var columnId = UUID.randomUUID();

        doThrow(new ConflictException("Não é possível excluir uma coluna que possui cards."))
                .when(boardColumnService).delete(projectId, columnId);

        mockMvc.perform(delete("/api/projects/{projectId}/columns/{columnId}", projectId, columnId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Não é possível excluir uma coluna que possui cards.")));
    }

    @Test
    @WithMockUser
    void shouldReturnConflictWhenReorderColumnsIsInvalid() throws Exception {
        var projectId = UUID.randomUUID();

        when(boardColumnService.reorder(eq(projectId), any()))
                .thenThrow(new ConflictException("A lista enviada para reordenação é inválida."));

        mockMvc.perform(patch("/api/projects/{projectId}/columns/reorder", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "columnIds": ["11111111-1111-1111-1111-111111111111"]
                        }
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("A lista enviada para reordenação é inválida.")));
    }

    private BoardColumnResponse createColumnResponse(UUID projectId, String name, Integer position) {
        return new BoardColumnResponse(
                UUID.randomUUID(),
                projectId,
                name,
                position,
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
