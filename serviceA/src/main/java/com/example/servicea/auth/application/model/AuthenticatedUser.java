package com.example.servicea.auth.application.model;

import com.example.servicea.userV1.domain.UserV1;

public record AuthenticatedUser(UserV1 user, IssuedTokens tokens) {
}
