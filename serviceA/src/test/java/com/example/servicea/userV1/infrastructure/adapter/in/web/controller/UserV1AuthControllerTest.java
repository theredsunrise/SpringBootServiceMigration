package com.example.servicea.userV1.infrastructure.adapter.in.web.controller;

import com.example.servicea.auth.application.command.RefreshTokensCommand;
import com.example.servicea.auth.application.command.UserV1LoginCommand;
import com.example.servicea.auth.application.model.AuthenticatedUser;
import com.example.servicea.auth.application.model.IssuedTokens;
import com.example.servicea.auth.application.port.in.AuthenticationUseCases;
import com.example.servicea.auth.domain.Role;
import com.example.servicea.auth.infrastructure.adapter.out.auth.SecurityConfig;
import com.example.servicea.auth.infrastructure.adapter.out.auth.SecurityUtilsImpl;
import com.example.servicea.auth.infrastructure.adapter.out.auth.model.JwtAuthAppProperties;
import com.example.servicea.shared.infrastructure.adapter.in.web.exception.GlobalExceptionHandler;
import com.example.servicea.shared.infrastructure.adapter.in.web.model.PageWrapper;
import com.example.servicea.shared.util.UUIDv7Generator;
import com.example.servicea.support.CacheTestConfiguration;
import com.example.servicea.support.JwtPropertiesConfiguration;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import com.example.servicea.userV1.application.port.in.UserV1UseCases;
import com.example.servicea.userV1.domain.UserV1;
import com.example.servicea.userV1.infrastructure.adapter.in.web.mapper.UserV1RestMapperImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@WebMvcTest(UserV1Controller.class)
@ActiveProfiles("test")
@Import({GlobalExceptionHandler.class, UserV1RestMapperImpl.class, CacheTestConfiguration.class,
        SecurityConfig.class, SecurityUtilsImpl.class, JwtPropertiesConfiguration.class})
class UserV1AuthControllerTest {
    @Autowired
    MockMvcTester mvc;
    @Autowired
    JwtEncoder jwtEncoder;
    @Autowired
    @Qualifier("refreshDecoder")
    JwtDecoder refreshTokenDecoder;
    @MockitoBean
    UserV1UseCases userUseCases;
    @MockitoBean
    AuthenticationUseCases authenticationUseCases;

    private UUID userId;
    private UserV1 user;

    @BeforeEach
    void setUp() {
        userId = UUIDv7Generator.randomUUID();
        Instant now = Instant.parse("2026-01-01T12:00:00Z");
        user = new UserV1(userId, "alice", "Alice", Role.USER, "{noop}password", now, now);
    }

    @Test
    void registersUserAndReturnsJwtTokenPair() throws Exception {
        String accessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS);
        String refreshToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_REFRESH);
        when(authenticationUseCases.register(
                new UserV1RegisterCommand("alice", "Alice", Role.USER, "password")))
                .thenReturn(new AuthenticatedUser(user, new IssuedTokens(accessToken, refreshToken)));

        assertThat(mvc.post().uri("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "username": "alice",
                          "name": "Alice",
                          "role": "%s",
                          "password": "password"
                        }
                        """.formatted(Role.USER.name())))
                .hasStatus(201)
                .hasHeader("Location", "http://localhost/api/v1/users/" + userId)
                .bodyJson().isLenientlyEqualTo("""
                        {
                          "user": {
                            "id": "%s",
                            "username": "alice",
                            "name": "Alice",
                            "createdAt": "2026-01-01T12:00:00Z",
                            "updatedAt": "2026-01-01T12:00:00Z"
                          },
                          "tokens": {
                            "accessToken": "%s",
                            "refreshToken": "%s"
                          }
                        }
                        """.formatted(userId, accessToken, refreshToken));

        verify(authenticationUseCases).register(
                new UserV1RegisterCommand("alice", "Alice", Role.USER, "password"));
    }

    @Test
    void logsInAndReturnsJwtTokenPair() throws Exception {
        String accessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS);
        String refreshToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_REFRESH);
        when(authenticationUseCases.login(new UserV1LoginCommand("alice", "password")))
                .thenReturn(new AuthenticatedUser(user, new IssuedTokens(accessToken, refreshToken)));

        assertThat(mvc.post().uri("/api/v1/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "username": "alice",
                          "password": "password"
                        }
                        """))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {
                          "user": {
                            "id": "%s",
                            "username": "alice",
                            "name": "Alice",
                            "createdAt": "2026-01-01T12:00:00Z",
                            "updatedAt": "2026-01-01T12:00:00Z"
                          },
                          "tokens": {
                            "accessToken": "%s",
                            "refreshToken": "%s"
                          }
                        }
                        """.formatted(userId, accessToken, refreshToken));

        verify(authenticationUseCases).login(new UserV1LoginCommand("alice", "password"));
    }

    @Test
    void refreshesTokensUsingRefreshJwtInRequestBody() throws Exception {
        String refreshToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_REFRESH);
        String newAccessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS);
        String newRefreshToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_REFRESH);
        when(authenticationUseCases.refreshTokens(new RefreshTokensCommand(refreshToken)))
                .thenReturn(java.util.Optional.of(new IssuedTokens(newAccessToken, newRefreshToken)));

        assertThat(mvc.post().uri("/api/v1/users/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "refreshToken": "%s"
                        }
                        """.formatted(refreshToken)))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {
                          "accessToken": "%s",
                          "refreshToken": "%s"
                        }
                        """.formatted(newAccessToken, newRefreshToken));

        verify(authenticationUseCases).refreshTokens(new RefreshTokensCommand(refreshToken));
    }

    @Test
    void acceptsAccessJwtAsBearerForProtectedEndpoint() throws Exception {
        when(userUseCases.list(any())).thenReturn(new PageWrapper<>(List.of(user),
                new PageWrapper.PageInfo(0, 1, 20, 1)));
        String accessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS, Role.USER);

        assertThat(mvc.get().uri("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {
                          "items": [{
                            "id": "%s",
                            "username": "alice",
                            "name": "Alice",
                            "createdAt": "2026-01-01T12:00:00Z",
                            "updatedAt": "2026-01-01T12:00:00Z"
                          }],
                          "pagination": {
                            "currentPage": 0,
                            "totalPages": 1,
                            "pageSize": 20,
                            "totalItems": 1
                          }
                        }
                        """.formatted(userId));

    }

    @Test
    void rejectsRefreshJwtWhenUsedAsBearerForProtectedEndpoint() throws Exception {
        String refreshToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_REFRESH, Role.USER);

        assertThat(mvc.get().uri("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + refreshToken))
                .hasStatus(401);

    }

    @Test
    void refreshDecoderAcceptsRefreshJwtAndRejectsAccessJwt() {
        String refreshToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_REFRESH, Role.USER);
        String accessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS, Role.USER);

        assertThat(refreshTokenDecoder.decode(refreshToken)).isNotNull();
        assertThrows(JwtException.class, () -> refreshTokenDecoder.decode(accessToken));
    }

    @Test
    void userRoleCannotDeleteUser() {
        String userAccessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS, Role.USER);

        assertThat(mvc.delete().uri("/api/v1/users/{id}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAccessToken))
                .hasStatus(403);

        verifyNoInteractions(userUseCases);
    }

    @Test
    void adminRoleCanDeleteUser() {
        when(userUseCases.delete(userId)).thenReturn(user);
        String adminAccessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS, Role.ADMIN);

        assertThat(mvc.delete().uri("/api/v1/users/{id}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {
                          "id": "%s",
                          "username": "alice",
                          "name": "Alice",
                          "createdAt": "2026-01-01T12:00:00Z",
                          "updatedAt": "2026-01-01T12:00:00Z"
                        }
                        """.formatted(userId));

        verify(userUseCases).delete(userId);
    }

    @Test
    void userRoleCanReadOwnResource() {
        when(userUseCases.get(userId)).thenReturn(user);
        String userAccessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS, Role.USER);

        assertThat(mvc.get().uri("/api/v1/users/{id}", userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAccessToken))
                .hasStatusOk()
                .bodyJson().isLenientlyEqualTo("""
                        {
                          "id": "%s",
                          "username": "alice",
                          "name": "Alice",
                          "createdAt": "2026-01-01T12:00:00Z",
                          "updatedAt": "2026-01-01T12:00:00Z"
                        }
                        """.formatted(userId));

        verify(userUseCases).get(userId);
    }

    @Test
    void userRoleCannotReadAnotherUsersResource() {
        UUID anotherUserId = UUIDv7Generator.randomUUID();
        String userAccessToken = jwtToken(JwtAuthAppProperties.TOKEN_TYPE_ACCESS, Role.USER);

        assertThat(mvc.get().uri("/api/v1/users/{id}", anotherUserId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAccessToken))
                .hasStatus(403);

        verifyNoInteractions(userUseCases);
    }

    private String jwtToken(String tokenType) {
        return jwtToken(tokenType, Role.USER);
    }

    private String jwtToken(String tokenType, Role role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("UserV1AuthControllerTest")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .subject(userId.toString())
                .id(UUID.randomUUID().toString())
                .claim("username", "alice")
                .claim(JwtAuthAppProperties.CLAIM_ROLE, role.name())
                .claim("token_type", tokenType)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }
}
