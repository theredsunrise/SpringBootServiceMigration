package com.example.servicea.userV1.infrastructure.adapter.in.web.dto;

import com.example.servicea.auth.domain.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(example = """
        {
          "username": "alice",
          "name": "Alice Smith",
          "role": "USER",
          "password": "skjh@765@#"
        }
        """)
public record UserV1RegisterRequest(
        @Schema(description = "Unique, case-sensitive username.", example = "alice")
        @NotBlank @Size(max = 40) String username,
        @Schema(description = "User's display name.", example = "Alice Smith")
        @NotBlank @Size(max = 100) String name,
        @NotNull Role role,
        @Schema(description = "User's password.", example = "skjh@765@#")
        @NotBlank @Size(max = 40) String password
) {
}
