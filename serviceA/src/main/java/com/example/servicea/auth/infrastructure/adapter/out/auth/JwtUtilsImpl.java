package com.example.servicea.auth.infrastructure.adapter.out.auth;

import com.example.servicea.auth.application.exception.CustomAuthenticationException;
import com.example.servicea.auth.application.model.JwtParams;
import com.example.servicea.auth.application.port.out.JwtUtils;
import com.example.servicea.auth.infrastructure.adapter.out.auth.model.JwtAuthAppProperties;
import com.example.servicea.userV1.domain.UserV1;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
public class JwtUtilsImpl implements JwtUtils {
    private final JwtEncoder jwtEncoder;
    private final JwtDecoder refreshJwtDecoder;
    private final JwtAuthAppProperties properties;

    public JwtUtilsImpl(
            JwtEncoder jwtEncoder,
            @Qualifier("refreshDecoder") JwtDecoder refreshDecoder,
            JwtAuthAppProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.refreshJwtDecoder = refreshDecoder;
        this.properties = properties;
    }

    @Override
    public String generateAccessToken(UserV1 user) {
        return encode(user, UUID.randomUUID(), JwtAuthAppProperties.TOKEN_TYPE_ACCESS,
                properties.accessTokenTtl());
    }

    public Duration accessTokenTtl() {
        return properties.accessTokenTtl();
    }

    public Duration refreshTokenTtl() {
        return properties.refreshTokenTtl();
    }

    @Override
    public String generateRefreshToken(UserV1 user, UUID jti) {
        return encode(user, jti, JwtAuthAppProperties.TOKEN_TYPE_REFRESH, properties.refreshTokenTtl());
    }

    @Override
    public JwtParams validateRefreshTokenAndGetParams(String refreshToken) {
        Jwt jwt;
        try {
            jwt = refreshJwtDecoder.decode(refreshToken);
        } catch (JwtException e) {
            throw CustomAuthenticationException.invalidRefreshToken();
        }
        try {
            var refreshTokenId = UUID.fromString(jwt.getId());
            var userId = UUID.fromString(jwt.getSubject());
            return new JwtParams(refreshTokenId, userId);
        } catch (Exception e) {
            log.error("Problem to extract token ID.", e);
            throw CustomAuthenticationException.invalidRefreshToken();
        }
    }

    private String encode(UserV1 user, UUID jti, String type, Duration ttl) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(properties.issuer()).issuedAt(now)
                .expiresAt(now.plus(ttl))
                .id(jti.toString())
                .subject(user.getId().toString())
                .claim(JwtAuthAppProperties.CLAIM_USERNAME, user.getUsername())
                .claim(JwtAuthAppProperties.CLAIM_ROLE, user.getRole())
                .claim(JwtAuthAppProperties.CLAIM_TOKEN_TYPE, type).build();
        JwsHeader header = JwsHeader.with(JwtAuthAppProperties.JWS_ALGORITHM).build();
        JwtEncoderParameters parameters = JwtEncoderParameters.from(header, claims);
        return jwtEncoder.encode(parameters).getTokenValue();
    }
}
