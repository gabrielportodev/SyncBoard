package me.gabrielporto.syncboard.backend.auth.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.dto.AuthResponse;
import me.gabrielporto.syncboard.backend.auth.dto.AuthSession;
import me.gabrielporto.syncboard.backend.auth.dto.LoginRequest;
import me.gabrielporto.syncboard.backend.auth.dto.RegisterRequest;
import me.gabrielporto.syncboard.backend.auth.dto.UserResponse;
import me.gabrielporto.syncboard.backend.shared.exception.ConflictException;
import me.gabrielporto.syncboard.backend.shared.exception.InvalidCredentialsException;
import me.gabrielporto.syncboard.backend.user.domain.User;
import me.gabrielporto.syncboard.backend.user.domain.UserRole;
import me.gabrielporto.syncboard.backend.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthSession register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new ConflictException("As senhas informadas não conferem.");
        }

        var email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("E-mail já cadastrado.");
        }

        var user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER);

        var savedUser = userRepository.save(user);
        var token = jwtService.generateToken(savedUser);
        var response = new AuthResponse("Usuário cadastrado com sucesso.", UserResponse.from(savedUser));

        return new AuthSession(token, response);
    }

    @Transactional(readOnly = true)
    public AuthSession login(LoginRequest request) {
        var email = normalizeEmail(request.email());
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidCredentialsException("E-mail ou senha inválidos."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException("E-mail ou senha inválidos.");
        }

        var token = jwtService.generateToken(user);
        var response = new AuthResponse("Login realizado com sucesso.", UserResponse.from(user));

        return new AuthSession(token, response);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
