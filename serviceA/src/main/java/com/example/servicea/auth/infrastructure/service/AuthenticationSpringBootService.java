package com.example.servicea.auth.infrastructure.service;

import com.example.servicea.auth.application.command.UserV1LoginCommand;
import com.example.servicea.auth.application.command.RefreshTokensCommand;
import com.example.servicea.auth.application.model.AuthenticatedUser;
import com.example.servicea.auth.application.model.IssuedTokens;
import com.example.servicea.auth.application.port.in.AuthenticationUseCases;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthenticationSpringBootService implements AuthenticationUseCases {
    private final AuthenticationUseCases authService;

    public AuthenticationSpringBootService(AuthenticationServiceFactory factory) {
        this.authService = factory.create();
    }

    @Override
    @Transactional
    public AuthenticatedUser register(UserV1RegisterCommand command) {
        return authService.register(command);
    }

    @Override
    @Transactional
    public AuthenticatedUser login(UserV1LoginCommand command) {
        return authService.login(command);
    }

    @Override
    @Transactional
    public Optional<IssuedTokens> refreshTokens(RefreshTokensCommand command) {
        return authService.refreshTokens(command);
    }
}
