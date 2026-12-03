package com.example.servicea.userV1.infrastructure.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(example = """
        {
          "username": "alice",
          "password": "skjh@765@#"
        }
        """)
public record UserV1LoginRequest(
        @Schema(description = "Unique, case-sensitive username.", example = "alice")
        @NotBlank @Size(max = 40) String username,
        @Schema(description = "User's password.", example = "skjh@765@#")
        @NotBlank @Size(max = 40) String password
) {
}
