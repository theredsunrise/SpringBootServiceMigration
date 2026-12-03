package com.example.servicea.auth.application.model;

public record IssuedTokens(String accessToken, String refreshToken) {
    public IssuedTokens {
        if(accessToken == null || refreshToken == null) {
            throw new NullPointerException("Access token or refresh token is null.");
        }
    }
}
