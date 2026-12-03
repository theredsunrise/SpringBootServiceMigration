package com.example.servicea.userV1.domain;

import com.example.servicea.auth.domain.Role;
import com.example.servicea.shared.util.UUIDv7Generator;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@EqualsAndHashCode(of = "id")
public final class UserV1 {
    private final UUID id;
    private final String username;
    private final String name;
    private final Role role;
    private final String password;
    private final Instant createdAt;
    private final Instant updatedAt;

    public UserV1(UUID id,
                  String username,
                  String name,
                  Role role,
                  String password,
                  Instant createdAt,
                  Instant updatedAt) {
        if (id == null || username == null || username.length() > 40
                || name == null || name.length() > 100
                || createdAt == null || updatedAt == null
                || password == null || password.length() > 255
                || role == null || role.name().length() > 40) {
            throw new IllegalArgumentException("Invalid user fields.");
        }

        this.id = id;
        this.username = username.strip();
        this.name = name.strip();
        this.role = role;
        this.password = password.strip();
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static UserV1 create(String username, String name, Role role, String password) {
        Instant now = Instant.now();
        return new UserV1(UUIDv7Generator.randomUUID(),
                username,
                name,
                role,
                password,
                now,
                now);
    }

    public UserV1 change(String username, String name) {
        return new UserV1(id,
                username,
                name,
                role,
                password,
                createdAt, Instant.now());
    }
}
