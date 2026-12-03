package com.example.servicea.userV1.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Bearer access and refresh tokens.")
public record TokensResponse(
        @Schema(description = "Short-lived access token.") String accessToken,
        @NotBlank @Schema(description = "Refresh token used to obtain a new token pair.") String refreshToken) {
}
