package com.example.servicea.auth.infrastructure.adapter.out.auth.model;

import jakarta.annotation.Nonnull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties("jwt.auth")
public record JwtAuthAppProperties(
        @Nonnull String secret,
        @Nonnull Duration accessTokenTtl,
        @Nonnull Duration refreshTokenTtl,
        @Nonnull String issuer) {

    public static final String SECRET_KEY_JWS_ALGORITHM = "HmacSHA256";
    public static final MacAlgorithm JWS_ALGORITHM = MacAlgorithm.HS256;

    public static final String CLAIM_USERNAME = "username";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_TOKEN_TYPE = "token_type";
    public static final String TOKEN_TYPE_ACCESS = "access";
    public static final String TOKEN_TYPE_REFRESH = "refresh";
}
