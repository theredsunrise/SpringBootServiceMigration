package com.example.servicea.auth.application.port.out;

import com.example.servicea.auth.application.model.JwtParams;
import com.example.servicea.userV1.domain.UserV1;

import java.time.Duration;
import java.util.UUID;

public interface JwtUtils {

    Duration accessTokenTtl();

    Duration refreshTokenTtl();

    String generateAccessToken(UserV1 user);

    String generateRefreshToken(UserV1 user, UUID jti);

    JwtParams validateRefreshTokenAndGetParams(String refreshToken);
}
