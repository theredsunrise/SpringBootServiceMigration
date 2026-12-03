package com.example.servicea.auth.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public record RefreshToken(
        UUID id,
        UUID userId,
        String username,
        Instant expireAt,
        Boolean isRevoked
) {
    public RefreshToken {
        if (id == null || userId == null || username == null || expireAt == null || isRevoked == null) {
            throw new NullPointerException("Invalid refresh token fields.");
        }
    }

    public boolean isExpired() {
        return !expireAt.isAfter(Instant.now());
    }

    public boolean isValid() {
        return !isRevoked && !isExpired();
    }

    public Duration getCurrentDuration() {
        Duration ttl = Duration.between(Instant.now(), expireAt);
        if (ttl.isNegative() || ttl.isZero()) {
            throw new IllegalArgumentException("Refresh token must expire in the future.");
        }
        return ttl;
    }

    public RefreshToken changeRevoked(Boolean isRevoked) {
        return new RefreshToken(
                id,
                userId,
                username,
                expireAt,
                isRevoked
        );
    }
}
