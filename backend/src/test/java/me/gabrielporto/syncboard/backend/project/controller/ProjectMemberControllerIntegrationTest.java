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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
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
import me.gabrielporto.syncboard.backend.project.dto.ProjectMemberResponse;
import me.gabrielporto.syncboard.backend.project.service.ProjectMemberService;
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

@WebMvcTest(controllers = ProjectMemberController.class, excludeFilters = {
    @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthenticationFilter.class)
})
@Import({ApiExceptionHandler.class, ProjectMemberControllerIntegrationTest.TestSecurityConfig.class})
class ProjectMemberControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProjectMemberService projectMemberService;

    @Test
    @WithMockUser
    void shouldAddProjectMember() throws Exception {
        var projectId = UUID.randomUUID();
        var response = createMemberResponse(ProjectRole.MEMBER);

        when(projectMemberService.addMember(eq(projectId), any())).thenReturn(response);

        mockMvc.perform(post("/api/projects/{projectId}/members", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "membro@email.com",
                          "role": "MEMBER"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(response.id().toString())))
                .andExpect(jsonPath("$.email", is("membro@email.com")))
                .andExpect(jsonPath("$.role", is("MEMBER")));
    }

    @Test
    @WithMockUser
    void shouldListProjectMembers() throws Exception {
        var projectId = UUID.randomUUID();

        when(projectMemberService.listMembers(projectId)).thenReturn(List.of(
                createMemberResponse(ProjectRole.OWNER),
                createMemberResponse(ProjectRole.MEMBER)
        ));

        mockMvc.perform(get("/api/projects/{projectId}/members", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].role", is("OWNER")))
                .andExpect(jsonPath("$[1].role", is("MEMBER")));
    }

    @Test
    @WithMockUser
    void shouldUpdateProjectMemberRole() throws Exception {
        var projectId = UUID.randomUUID();
        var memberId = UUID.randomUUID();
        var response = createMemberResponse(ProjectRole.ADMIN);

        when(projectMemberService.updateRole(eq(projectId), eq(memberId), any())).thenReturn(response);

        mockMvc.perform(patch("/api/projects/{projectId}/members/{memberId}/role", projectId, memberId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "role": "ADMIN"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is("ADMIN")));
    }

    @Test
    @WithMockUser
    void shouldRemoveProjectMember() throws Exception {
        var projectId = UUID.randomUUID();
        var memberId = UUID.randomUUID();

        mockMvc.perform(delete("/api/projects/{projectId}/members/{memberId}", projectId, memberId))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser
    void shouldReturnForbiddenWhenCurrentUserCannotAddMember() throws Exception {
        var projectId = UUID.randomUUID();

        when(projectMemberService.addMember(eq(projectId), any()))
                .thenThrow(new AccessDeniedException("Você não tem permissão para gerenciar membros neste projeto."));

        mockMvc.perform(post("/api/projects/{projectId}/members", projectId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "membro@email.com",
                          "role": "MEMBER"
                        }
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Você não tem permissão para gerenciar membros neste projeto.")));
    }

    @Test
    @WithMockUser
    void shouldReturnForbiddenWhenCurrentUserCannotChangeRole() throws Exception {
        var projectId = UUID.randomUUID();
        var memberId = UUID.randomUUID();

        when(projectMemberService.updateRole(eq(projectId), eq(memberId), any()))
                .thenThrow(new AccessDeniedException("Apenas o dono do projeto pode alterar papéis de membros."));

        mockMvc.perform(patch("/api/projects/{projectId}/members/{memberId}/role", projectId, memberId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "role": "ADMIN"
                        }
                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("Apenas o dono do projeto pode alterar papéis de membros.")));
    }

    @Test
    @WithMockUser
    void shouldReturnConflictWhenRemovingOwner() throws Exception {
        var projectId = UUID.randomUUID();
        var memberId = UUID.randomUUID();

        doThrow(new ConflictException("Não é permitido remover o dono do projeto."))
                .when(projectMemberService).removeMember(projectId, memberId);

        mockMvc.perform(delete("/api/projects/{projectId}/members/{memberId}", projectId, memberId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("Não é permitido remover o dono do projeto.")));
    }

    private ProjectMemberResponse createMemberResponse(ProjectRole role) {
        return new ProjectMemberResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                role == ProjectRole.OWNER ? "Gabriel Porto" : "Maria Silva",
                role == ProjectRole.OWNER ? "gabriel@email.com" : "membro@email.com",
                role,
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
