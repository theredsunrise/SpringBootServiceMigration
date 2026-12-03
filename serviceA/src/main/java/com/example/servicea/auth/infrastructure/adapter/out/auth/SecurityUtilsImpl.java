package com.example.servicea.auth.infrastructure.adapter.out.auth;


import com.example.servicea.auth.application.port.out.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component("sec")
@RequiredArgsConstructor
public class SecurityUtilsImpl implements SecurityUtils {

    private final PasswordEncoder passwordEncoder;

    @Override
    public String hashPassword(String password) {
        return passwordEncoder.encode(password);
    }

    @Override
    public boolean matchPassword(String password, String hashPassword) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        return passwordEncoder.matches(password, hashPassword);
    }

    @Override
    public UUID currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new AccessDeniedException("User is not authenticated.");
        }
        return UUID.fromString(jwt.getSubject());
    }

    @Override
    public boolean canAccessUser(UUID targetUserId) {
        if (targetUserId == null) return false;
        return currentUserId().equals(targetUserId);
    }
}