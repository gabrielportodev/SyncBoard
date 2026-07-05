package me.gabrielporto.syncboard.backend.auth.service;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import me.gabrielporto.syncboard.backend.auth.security.CustomUserDetails;
import me.gabrielporto.syncboard.backend.shared.exception.UnauthorizedException;
import me.gabrielporto.syncboard.backend.user.domain.User;

@Service
public class CurrentUserService {

    public User getCurrentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new UnauthorizedException("Você precisa estar autenticado para acessar este recurso.");
        }

        return userDetails.getUser();
    }
}
