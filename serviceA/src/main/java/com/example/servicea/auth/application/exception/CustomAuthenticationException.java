package com.example.servicea.auth.application.exception;

import org.springframework.security.authentication.BadCredentialsException;

public class CustomAuthenticationException extends BadCredentialsException {

    public CustomAuthenticationException(String message) {
        super(message);
    }

    public static CustomAuthenticationException invalidUsernameOrPassword() {
        return new CustomAuthenticationException("Invalid username/password.");
    }

    public static CustomAuthenticationException invalidRefreshToken() {
        return new CustomAuthenticationException("Invalid refresh token.");
    }
}
