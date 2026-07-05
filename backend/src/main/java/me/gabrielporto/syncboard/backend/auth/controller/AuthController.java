package me.gabrielporto.syncboard.backend.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import me.gabrielporto.syncboard.backend.auth.dto.AuthResponse;
import me.gabrielporto.syncboard.backend.auth.dto.LoginRequest;
import me.gabrielporto.syncboard.backend.auth.dto.RegisterRequest;
import me.gabrielporto.syncboard.backend.auth.dto.UserResponse;
import me.gabrielporto.syncboard.backend.auth.service.AuthService;
import me.gabrielporto.syncboard.backend.auth.service.AuthCookieService;
import me.gabrielporto.syncboard.backend.auth.service.CurrentUserService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuthCookieService authCookieService;
    private final CurrentUserService currentUserService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        var session = authService.register(request);
        var cookie = authCookieService.createAuthenticationCookie(session.accessToken());

        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(session.response());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        var session = authService.login(request);
        var cookie = authCookieService.createAuthenticationCookie(session.accessToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(session.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        var cookie = authCookieService.createRemovalCookie();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me() {
        return ResponseEntity.ok(UserResponse.from(currentUserService.getCurrentUser()));
    }
}
