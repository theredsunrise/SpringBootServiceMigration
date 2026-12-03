package com.example.servicea.auth.application.model;

import java.util.UUID;

public record JwtParams(UUID refreshTokenId, UUID userId) {
    public JwtParams {
        if(refreshTokenId == null || userId == null) {
            throw new NullPointerException("Refresh token or user name is null.");
        }
    }
}
