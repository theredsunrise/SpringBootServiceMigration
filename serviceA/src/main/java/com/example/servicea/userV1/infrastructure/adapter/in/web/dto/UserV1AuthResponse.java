package com.example.servicea.userV1.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Authenticated user and the tokens issued for the session.", example = """
        {
          "user": {
            "id": "8f2a9d72-5f46-4c54-9ea1-10ee21d227c5",
            "username": "alice",
            "name": "Alice Smith",
            "createdAt": "2026-01-01T12:00:00Z",
            "updatedAt": "2026-01-01T12:00:00Z"
          },
          "tokens": {
            "accessToken": "eyJ...access",
            "refreshToken": "eyJ...refresh"
          }
        }
        """)
public record UserV1AuthResponse(
        @NotNull @Valid
        @Schema(description = "Authenticated user details.", requiredMode = Schema.RequiredMode.REQUIRED)
        UserV1Response user,
        @NotNull @Valid
        @Schema(description = "Access and refresh tokens.", requiredMode = Schema.RequiredMode.REQUIRED)
        TokensResponse tokens) {
}
