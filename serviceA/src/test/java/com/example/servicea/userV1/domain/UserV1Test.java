package com.example.servicea.userV1.domain;

import com.example.servicea.auth.domain.Role;
import com.example.servicea.shared.util.UUIDv7Generator;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserV1Test {
    private static final String PASSWORD_HASH = "{noop}dummy-password";

    @Test
    void createGeneratesIdentityAndUtcInstants() {
        UserV1 user = UserV1.create("alice", "Alice", Role.USER, PASSWORD_HASH);
        assertEquals(36, user.getId().toString().length());
        assertEquals(user.getCreatedAt(), user.getUpdatedAt());
        assertEquals(Instant.class, user.getCreatedAt().getClass());
        assertEquals(Role.USER, user.getRole());
        assertEquals(PASSWORD_HASH, user.getPassword());
    }

    @Test
    void fieldsAreBoundedAndEqualityUsesOnlyIdentity() {
        UUID id = UUIDv7Generator.randomUUID();
        Instant now = Instant.now();
        UserV1 first = new UserV1(id, "alice", "Alice", Role.USER, PASSWORD_HASH, now, now);
        UserV1 renamed = new UserV1(id, "alice2", "Alicia", Role.USER, PASSWORD_HASH, now, now.plusSeconds(1));
        assertEquals(first, renamed);
        assertEquals(first.hashCode(), renamed.hashCode());
        assertNotEquals(first, UserV1.create("alice", "Alice", Role.USER, PASSWORD_HASH));
        assertThrows(IllegalArgumentException.class,
                () -> new UserV1(id, "x".repeat(41), "Alice", Role.USER, PASSWORD_HASH, now, now));
        assertThrows(IllegalArgumentException.class,
                () -> new UserV1(id, "alice", "x".repeat(101), Role.USER, PASSWORD_HASH, now, now));
    }
}
