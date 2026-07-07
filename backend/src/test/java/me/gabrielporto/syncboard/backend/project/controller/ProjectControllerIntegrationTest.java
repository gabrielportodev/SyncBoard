package me.gabrielporto.syncboard.backend.project.controller;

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
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import me.gabrielporto.syncboard.backend.auth.security.JwtAuthenticationFilter;
import me.gabrielporto.syncboard.backend.project.domain.ProjectRole;
import me.gabrielporto.syncboard.backend.project.dto.ProjectResponse;
import me.gabrielporto.syncboard.backend.project.service.ProjectService;
import me.gabrielporto.syncboard.backend.shared.dto.ErrorResponse;
import me.gabrielporto.syncboard.backend.shared.exception.ApiExceptionHandler;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProjectController.class, excludeFilters = {
    @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class)
})
@Import({ApiExceptionHandler.class, ProjectControllerIntegrationTest.TestSecurityConfig.class})
class ProjectControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProjectService projectService;

    @Test
    @WithMockUser
    void shouldCreateProjectWhenAuthenticated() throws Exception {
        var response = createProjectResponse(ProjectRole.OWNER);

        when(projectService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Aplicativo SyncBoard",
                          "description": "Projeto para organizar tarefas."
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(response.id().toString())))
                .andExpect(jsonPath("$.name", is("Aplicativo SyncBoard")))
                .andExpect(jsonPath("$.currentUserRole", is("OWNER")));
    }

    @Test
    void shouldReturnUnauthorizedWhenCreateProjectHasNoToken() throws Exception {
        mockMvc.perform(post("/api/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Aplicativo SyncBoard"
                        }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Você precisa estar autenticado para acessar este recurso.")));
    }

    @Test
    @WithMockUser
    void shouldListCurrentUserProjects() throws Exception {
        when(projectService.listCurrentUserProjects()).thenReturn(List.of(createProjectResponse(ProjectRole.ADMIN)));

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].currentUserRole", is("ADMIN")));
    }

    @Test
    @WithMockUser
    void shouldReturnForbiddenWhenCurrentUserCannotAccessProject() throws Exception {
        var projectId = UUID.randomUUID();

        when(projectService.findById(projectId))
                .thenThrow(new AccessDeniedException("Você não tem permissão para acessar este projeto."));

        mockMvc.perform(get("/api/projects/{projectId}", projectId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Você não tem permissão para acessar este projeto.")));
    }

    @Test
    @WithMockUser
    void shouldReturnNotFoundWhenProjectIdIsInvalid() throws Exception {
        mockMvc.perform(get("/api/projects/{projectId}", "id-invalido"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Recurso não encontrado.")));
    }

    @Test
    @WithMockUser
    void shouldReturnForbiddenWhenCurrentUserCannotUpdateProject() throws Exception {
        var projectId = UUID.randomUUID();

        when(projectService.update(eq(projectId), any()))
                .thenThrow(new AccessDeniedException("Você não tem permissão para editar este projeto."));

        mockMvc.perform(put("/api/projects/{projectId}", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "name": "Novo nome do projeto"
                        }
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Você não tem permissão para editar este projeto.")));
    }

    @Test
    @WithMockUser
    void shouldReturnForbiddenWhenCurrentUserCannotDeleteProject() throws Exception {
        var projectId = UUID.randomUUID();

        doThrow(new AccessDeniedException("Você não tem permissão para excluir este projeto."))
                .when(projectService).delete(projectId);

        mockMvc.perform(delete("/api/projects/{projectId}", projectId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Você não tem permissão para excluir este projeto.")));
    }

    private ProjectResponse createProjectResponse(ProjectRole role) {
        return new ProjectResponse(
                UUID.randomUUID(),
                "Aplicativo SyncBoard",
                "Projeto para organizar tarefas.",
                UUID.randomUUID(),
                "Gabriel Porto",
                role,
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
