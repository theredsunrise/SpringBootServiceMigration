package com.example.servicea.auth.infrastructure.service;

import com.example.servicea.auth.application.port.out.JwtUtils;
import com.example.servicea.auth.application.port.out.RefreshTokenPersistencePort;
import com.example.servicea.auth.application.port.out.SecurityUtils;
import com.example.servicea.auth.application.service.AuthenticationService;
import com.example.servicea.userV1.application.port.in.UserV1UseCases;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthenticationServiceFactory {
    private final SecurityUtils securityUtils;
    private final RefreshTokenPersistencePort refreshTokenRepository;
    private final UserV1UseCases userV1UseCases;
    private final JwtUtils jwtUtils;

    public AuthenticationService create() {
        return new AuthenticationService(
                securityUtils,
                refreshTokenRepository,
                userV1UseCases,
                jwtUtils
        );
    }
}
