package com.example.servicea.auth.application.service;

import com.example.servicea.auth.application.command.RefreshTokensCommand;
import com.example.servicea.auth.application.command.UserV1LoginCommand;
import com.example.servicea.auth.application.exception.CustomAuthenticationException;
import com.example.servicea.auth.application.exception.TooManyLoginsException;
import com.example.servicea.auth.application.model.AuthenticatedUser;
import com.example.servicea.auth.application.port.in.AuthenticationUseCases;
import com.example.servicea.auth.application.port.out.RefreshTokenPersistencePort;
import com.example.servicea.auth.domain.RefreshToken;
import com.example.servicea.auth.domain.Role;
import com.example.servicea.auth.infrastructure.adapter.out.auth.JwtUtilsImpl;
import com.example.servicea.auth.infrastructure.adapter.out.auth.SecurityConfig;
import com.example.servicea.auth.infrastructure.adapter.out.auth.SecurityUtilsImpl;
import com.example.servicea.auth.infrastructure.adapter.out.auth.model.JwtAuthAppProperties;
import com.example.servicea.auth.infrastructure.service.AuthenticationServiceFactory;
import com.example.servicea.auth.infrastructure.service.AuthenticationSpringBootService;
import com.example.servicea.shared.infrastructure.adapter.in.web.exception.GlobalExceptionHandler;
import com.example.servicea.shared.util.UUIDv7Generator;
import com.example.servicea.support.CacheTestConfiguration;
import com.example.servicea.support.JwtPropertiesConfiguration;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import com.example.servicea.userV1.application.port.in.UserV1UseCases;
import com.example.servicea.userV1.domain.UserV1;
import com.example.servicea.userV1.infrastructure.adapter.in.web.controller.UserV1Controller;
import com.example.servicea.userV1.infrastructure.adapter.in.web.mapper.UserV1RestMapperImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@WebMvcTest(UserV1Controller.class)
@Import({
        SecurityConfig.class,
        JwtUtilsImpl.class,
        SecurityUtilsImpl.class,
        AuthenticationServiceFactory.class,
        AuthenticationSpringBootService.class,
        JwtPropertiesConfiguration.class,
        CacheTestConfiguration.class,
        GlobalExceptionHandler.class,
        UserV1RestMapperImpl.class
})
class AuthenticationServiceTest {
    @Autowired
    AuthenticationUseCases authenticationService;
    @Autowired
    JwtAuthAppProperties properties;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    JwtDecoder accessDecoder;
    @Autowired
    @Qualifier("refreshDecoder")
    JwtDecoder refreshDecoder;

    @MockitoBean
    UserV1UseCases users;
    @MockitoBean
    RefreshTokenPersistencePort refreshTokensRepository;

    private final Map<UUID, RefreshToken> storedRefreshTokens = new HashMap<>();
    private UUID userId;
    private UserV1 user;

    @BeforeEach
    void setUp() {
        storedRefreshTokens.clear();
        userId = UUIDv7Generator.randomUUID();
        Instant now = Instant.parse("2026-01-01T12:00:00Z");
        user = new UserV1(userId, "alice", "Alice", Role.USER,
                passwordEncoder.encode("password"), now, now);

        when(refreshTokensRepository.create(any(RefreshToken.class))).thenAnswer(invocation -> {
            RefreshToken token = invocation.getArgument(0);
            storedRefreshTokens.put(token.id(), token);
            return token;
        });
        when(refreshTokensRepository.findAllByUserIdAndValid(any(UUID.class))).thenAnswer(invocation -> {
            UUID requestedUserId = invocation.getArgument(0);
            return storedRefreshTokens.values().stream()
                    .filter(token -> token.userId().equals(requestedUserId) && token.isValid())
                    .toList();
        });
        when(refreshTokensRepository.delete(any(RefreshToken.class))).thenAnswer(invocation -> {
            RefreshToken token = invocation.getArgument(0);
            return Optional.ofNullable(storedRefreshTokens.remove(token.id()));
        });
    }

    @Test
    void registerIssuesTokensWithConfiguredTtls() {
        UserV1RegisterCommand command = registerCommand();
        when(users.create(command)).thenReturn(user);

        AuthenticatedUser result = authenticationService.register(command);

        assertTokenTtl(accessDecoder.decode(result.tokens().accessToken()),
                JwtAuthAppProperties.TOKEN_TYPE_ACCESS, properties.accessTokenTtl());
        Jwt refreshJwt = refreshDecoder.decode(result.tokens().refreshToken());
        assertTokenTtl(refreshJwt, JwtAuthAppProperties.TOKEN_TYPE_REFRESH, properties.refreshTokenTtl());
        assertThat(refreshJwt.getSubject()).isEqualTo(userId.toString());
        assertThat(storedRefreshTokens).containsKey(UUID.fromString(refreshJwt.getId()));

        verify(users).create(command);
        verify(refreshTokensRepository).create(any(RefreshToken.class));
    }

    @Test
    void loginIssuesTokensWithConfiguredTtls() {
        when(users.get("alice")).thenReturn(user);
        when(refreshTokensRepository.findAllByUserIdAndValid(userId)).thenReturn(List.of());

        AuthenticatedUser result = authenticationService.login(new UserV1LoginCommand("alice", "password"));

        assertTokenTtl(accessDecoder.decode(result.tokens().accessToken()),
                JwtAuthAppProperties.TOKEN_TYPE_ACCESS, properties.accessTokenTtl());
        assertTokenTtl(refreshDecoder.decode(result.tokens().refreshToken()),
                JwtAuthAppProperties.TOKEN_TYPE_REFRESH, properties.refreshTokenTtl());

        verify(users).get("alice");
        verify(refreshTokensRepository).findAllByUserIdAndValid(userId);
        verify(refreshTokensRepository).create(any(RefreshToken.class));
    }

    @Test
    void refreshRotatesTokenPair() {
        when(users.create(registerCommand())).thenReturn(user);
        when(users.get(userId)).thenReturn(user);

        AuthenticatedUser registered = authenticationService.register(registerCommand());
        Jwt oldRefreshJwt = refreshDecoder.decode(registered.tokens().refreshToken());
        Jwt oldAccessJwt = accessDecoder.decode(registered.tokens().accessToken());
        UUID oldTokenId = UUID.fromString(oldRefreshJwt.getId());
        RefreshToken oldPersistedToken = storedRefreshTokens.get(oldTokenId);

        var result = authenticationService.refreshTokens(
                new RefreshTokensCommand(registered.tokens().refreshToken())).orElseThrow();

        Jwt newAccessJwt = accessDecoder.decode(result.accessToken());
        Jwt newRefreshJwt = refreshDecoder.decode(result.refreshToken());
        assertTokenTtl(newAccessJwt, JwtAuthAppProperties.TOKEN_TYPE_ACCESS, properties.accessTokenTtl());
        assertTokenTtl(newRefreshJwt, JwtAuthAppProperties.TOKEN_TYPE_REFRESH, properties.refreshTokenTtl());
        assertThat(result.accessToken()).isNotEqualTo(registered.tokens().accessToken());
        assertThat(newAccessJwt.getExpiresAt()).isAfterOrEqualTo(oldAccessJwt.getExpiresAt());
        assertThat(result.refreshToken()).isNotEqualTo(registered.tokens().refreshToken());
        assertThat(newRefreshJwt.getId()).isNotEqualTo(oldTokenId.toString());
        assertThat(storedRefreshTokens).doesNotContainKey(oldTokenId)
                .containsKey(UUID.fromString(newRefreshJwt.getId()));

        verify(refreshTokensRepository).delete(oldPersistedToken);
        verify(users).get(userId);
    }

    @Test
    void loginRejectsThreeActiveSessions() {
        when(users.get("alice")).thenReturn(user);
        Instant expiresAt = Instant.now().plus(properties.refreshTokenTtl());
        for (int i = 0; i < 3; i++) {
            RefreshToken activeSession = new RefreshToken(
                    UUID.randomUUID(), userId, user.getUsername(), expiresAt, false);
            storedRefreshTokens.put(activeSession.id(), activeSession);
        }

        assertThrows(TooManyLoginsException.class,
                () -> authenticationService.login(new UserV1LoginCommand("alice", "password")));

        verify(refreshTokensRepository).findAllByUserIdAndValid(userId);
        verify(refreshTokensRepository, never()).create(any(RefreshToken.class));
    }

    @Test
    void refreshRejectsAccessToken() {
        when(users.create(registerCommand())).thenReturn(user);
        AuthenticatedUser registered = authenticationService.register(registerCommand());

        assertThrows(CustomAuthenticationException.class,
                () -> authenticationService.refreshTokens(
                        new RefreshTokensCommand(registered.tokens().accessToken())));

        verify(refreshTokensRepository, never()).findAllByUserIdAndValid(userId);
    }

    private UserV1RegisterCommand registerCommand() {
        return new UserV1RegisterCommand("alice", "Alice", Role.USER, "password");
    }

    private void assertTokenTtl(Jwt jwt, String expectedType, Duration expectedTtl) {
        assertThat(jwt.getClaimAsString(JwtAuthAppProperties.CLAIM_TOKEN_TYPE)).isEqualTo(expectedType);
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(expectedTtl);
    }
}
