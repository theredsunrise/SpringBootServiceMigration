package com.example.servicea.auth.application.service;

import com.example.servicea.auth.application.command.RefreshTokensCommand;
import com.example.servicea.auth.application.command.UserV1LoginCommand;
import com.example.servicea.auth.application.exception.CustomAuthenticationException;
import com.example.servicea.auth.application.exception.TooManyLoginsException;
import com.example.servicea.auth.application.model.AuthenticatedUser;
import com.example.servicea.auth.application.model.IssuedTokens;
import com.example.servicea.auth.application.port.in.AuthenticationUseCases;
import com.example.servicea.auth.application.port.out.JwtUtils;
import com.example.servicea.auth.application.port.out.RefreshTokenPersistencePort;
import com.example.servicea.auth.application.port.out.SecurityUtils;
import com.example.servicea.auth.domain.RefreshToken;
import com.example.servicea.shared.exception.UserV1NotFoundException;
import com.example.servicea.shared.util.UUIDv7Generator;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import com.example.servicea.userV1.application.port.in.UserV1UseCases;
import com.example.servicea.userV1.domain.UserV1;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class AuthenticationService implements AuthenticationUseCases {

    private final SecurityUtils securityUtils;
    private final RefreshTokenPersistencePort refreshTokenRepository;
    private final UserV1UseCases userV1UseCases;
    private final JwtUtils jwtUtils;

    @Override
    public AuthenticatedUser register(UserV1RegisterCommand command) {
        var user = userV1UseCases.create(command);

        var issueTokens = issueAndPersistTokens(user);
        return new AuthenticatedUser(
                user,
                issueTokens
        );
    }

    private IssuedTokens issueAndPersistTokens(UserV1 user) {
        var tokenId = UUIDv7Generator.randomUUID();
        var accessTokenString = jwtUtils.generateAccessToken(user);
        var refreshTokenString = jwtUtils.generateRefreshToken(user, tokenId);

        var refreshTokenTtl = jwtUtils.refreshTokenTtl();
        var refreshTokenNew = new RefreshToken(
                tokenId,
                user.getId(),
                user.getUsername(),
                Instant.now().plus(refreshTokenTtl),
                false
        );

        refreshTokenRepository.create(refreshTokenNew);
        return new IssuedTokens(
                accessTokenString,
                refreshTokenString
        );
    }

    @Override
    public AuthenticatedUser login(UserV1LoginCommand command) {
        var user = findUserForAuthentication(command.username());
        if (!securityUtils.matchPassword(command.password(), user.getPassword())) {
            throw CustomAuthenticationException.invalidUsernameOrPassword();
        }
        if (refreshTokenRepository.findAllByUserIdAndValid(user.getId()).size() >= 3) {
            throw new TooManyLoginsException(3);
        }

        var issueTokens = issueAndPersistTokens(user);
        return new AuthenticatedUser(
                user,
                issueTokens
        );
    }

    @Override
    public Optional<IssuedTokens> refreshTokens(RefreshTokensCommand command) {
        var jwtParams = jwtUtils.validateRefreshTokenAndGetParams(command.refreshToken());
        var refreshToken = refreshTokenRepository.findAllByUserIdAndValid(jwtParams.userId()).stream().filter(
                        token -> Objects.equals(token.id(), jwtParams.refreshTokenId())
                ).findFirst()
                .orElseThrow(
                        CustomAuthenticationException::invalidRefreshToken
                );
        var userId = refreshToken.userId();
        refreshTokenRepository.delete(refreshToken);
        //refreshTokenRepository.update(refreshToken.changeRevoked(true));

        try {
            var user = userV1UseCases.get(userId);
            return Optional.of(issueAndPersistTokens(user));

        } catch (UserV1NotFoundException e) {
        } catch (Exception e) {
            String message = e.getMessage();
            log.error(message == null || message.endsWith(".") ? message : message + ".");
        }

        return Optional.empty();
    }

    private UserV1 findUserForAuthentication(String username) {
        try {
            return userV1UseCases.get(username);
        } catch (UserV1NotFoundException e) {
            throw CustomAuthenticationException.invalidUsernameOrPassword();
        }
    }
}
