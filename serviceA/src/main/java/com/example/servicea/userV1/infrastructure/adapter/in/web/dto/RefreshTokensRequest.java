package com.example.servicea.userV1.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokensRequest(
        @Schema(description = "A JWT refresh token for acquiring a new access and refresh token.",
                example = "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJ...")
        @NotBlank(message = "Refresh token must not be blank.")
        @Size(max = 2048, message = "Refresh token is too long.")
        String refreshToken) {
}
