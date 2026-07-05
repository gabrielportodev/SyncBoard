package me.gabrielporto.syncboard.backend.auth.service;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import me.gabrielporto.syncboard.backend.auth.dto.LoginRequest;
import me.gabrielporto.syncboard.backend.auth.dto.RegisterRequest;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.InvalidCredentialsException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import me.gabrielporto.syncboard.backend.user.domain.UserRole;
import me.gabrielporto.syncboard.backend.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void shouldRegisterUser() {
        var request = new RegisterRequest("Gabriel Porto", "GABRIEL@EMAIL.COM", "Senha123", "Senha123");
        var savedUser = createUser("gabriel@email.com", "encoded-password");

        when(userRepository.existsByEmail("gabriel@email.com")).thenReturn(false);
        when(passwordEncoder.encode("Senha123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtService.generateToken(savedUser)).thenReturn("token");

        var response = authService.register(request);

        var userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        assertThat(userCaptor.getValue().getEmail()).isEqualTo("gabriel@email.com");
        assertThat(userCaptor.getValue().getPassword()).isEqualTo("encoded-password");
        assertThat(userCaptor.getValue().getRole()).isEqualTo(UserRole.USER);
        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.response().message()).isEqualTo("Usuário cadastrado com sucesso.");
        assertThat(response.response().user().email()).isEqualTo("gabriel@email.com");
    }

    @Test
    void shouldRejectRegisterWithDuplicatedEmail() {
        var request = new RegisterRequest("Gabriel Porto", "gabriel@email.com", "Senha123", "Senha123");

        when(userRepository.existsByEmail("gabriel@email.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("E-mail já cadastrado.");
    }

    @Test
    void shouldRejectRegisterWithDifferentPasswordConfirmation() {
        var request = new RegisterRequest("Gabriel Porto", "gabriel@email.com", "Senha123", "Outra123");

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("As senhas informadas não conferem.");
    }

    @Test
    void shouldLoginUser() {
        var request = new LoginRequest("GABRIEL@EMAIL.COM", "Senha123");
        var user = createUser("gabriel@email.com", "encoded-password");

        when(userRepository.findByEmail("gabriel@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Senha123", "encoded-password")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("token");

        var response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.response().message()).isEqualTo("Login realizado com sucesso.");
        assertThat(response.response().user().email()).isEqualTo("gabriel@email.com");
    }

    @Test
    void shouldRejectLoginWithUnknownEmail() {
        var request = new LoginRequest("missing@email.com", "Senha123");

        when(userRepository.findByEmail("missing@email.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-mail ou senha inválidos.");
    }

    @Test
    void shouldRejectLoginWithInvalidPassword() {
        var request = new LoginRequest("gabriel@email.com", "Senha123");
        var user = createUser("gabriel@email.com", "encoded-password");

        when(userRepository.findByEmail("gabriel@email.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("E-mail ou senha inválidos.");
    }

    private User createUser(String email, String password) {
        var user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Gabriel Porto");
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(UserRole.USER);
        return user;
    }
}
