package com.example.servicea.auth.application.port.out;

import com.example.servicea.auth.domain.RefreshToken;

import java.util.List;
import java.util.UUID;

public interface RefreshTokenPersistencePort {
    List<RefreshToken> findAllByUserIdAndValid(UUID userId);

    RefreshToken create(RefreshToken refreshToken);

    RefreshToken update(RefreshToken refreshToken);
}
