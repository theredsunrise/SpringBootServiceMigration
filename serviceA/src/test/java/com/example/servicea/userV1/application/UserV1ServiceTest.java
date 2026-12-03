package com.example.servicea.userV1.application;

import com.example.servicea.shared.exception.UserV1NotFoundException;
import com.example.servicea.shared.exception.UsernameConflictException;
import com.example.servicea.shared.util.UUIDv7Generator;
import com.example.servicea.auth.domain.Role;
import com.example.servicea.auth.application.port.out.SecurityUtils;
import com.example.servicea.userV1.application.command.UserV1PatchCommand;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import com.example.servicea.userV1.application.command.UserV1UpdateCommand;
import com.example.servicea.userV1.application.port.out.UserV1PersistencePort;
import com.example.servicea.userV1.application.service.UserV1Service;
import com.example.servicea.userV1.domain.UserV1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserV1ServiceTest {
    private static final UUID USER_ID = UUID.fromString("8f2a9d72-5f46-4c54-9ea1-10ee21d227c5");
    private static final String PASSWORD = "dummy-password";
    private static final String PASSWORD_HASH = "{noop}dummy-password";

    @Mock
    private UserV1PersistencePort users;

    @Mock
    private SecurityUtils securityUtils;

    @InjectMocks
    private UserV1Service service;

    private UserV1 existingUser;

    @BeforeEach
    void setUp() {
        Instant now = Instant.parse("2026-01-01T12:00:00Z");
        existingUser = new UserV1(USER_ID, "alice", "Alice", Role.USER, PASSWORD_HASH, now, now);
    }

    @Test
    void createsUsersWithCaseDistinctUsernames() {
        when(users.create(any(UserV1.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtils.hashPassword(PASSWORD)).thenReturn(PASSWORD_HASH);

        UserV1 lowerCase = service.create(registerCommand("alice", "Alice"));
        UserV1 upperCase = service.create(registerCommand("Alice", "Different case"));

        assertEquals("alice", lowerCase.getUsername());
        assertEquals("Alice", upperCase.getUsername());
        assertEquals(Role.USER, lowerCase.getRole());
        assertEquals(PASSWORD_HASH, lowerCase.getPassword());
        verify(users).existsByUsername("alice");
        verify(users).existsByUsername("Alice");
    }

    @Test
    void rejectsDuplicateUsernamesAndMissingUsers() {
        UUID missingId = UUIDv7Generator.randomUUID();
        when(users.existsByUsername("alice")).thenReturn(true);
        when(users.existsByUsername("bob")).thenReturn(true);
        when(users.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(users.findById(missingId)).thenReturn(Optional.empty());

        assertThrows(UsernameConflictException.class,
                () -> service.create(registerCommand("alice", "Other")));
        assertThrows(UserV1NotFoundException.class, () -> service.get(missingId));
        assertThrows(UsernameConflictException.class,
                () -> service.update(USER_ID, new UserV1UpdateCommand("bob", "Renamed")));
        assertThrows(UsernameConflictException.class,
                () -> service.patch(USER_ID, new UserV1PatchCommand("bob", null)));
    }

    @Test
    void patchPreservesNullFieldsAndDeleteReturnsDeletedUser() {
        when(users.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(users.save(any(UserV1.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserV1 patched = service.patch(USER_ID, new UserV1PatchCommand(null, "Alicia"));
        UserV1 deleted = service.delete(USER_ID);

        assertEquals("alice", patched.getUsername());
        assertEquals("Alicia", patched.getName());
        assertEquals(existingUser, deleted);
        verify(users).delete(existingUser);
        verify(users, never()).existsByUsername("alice");
    }

    @Test
    void patchMergesNullableFieldsAndChecksOnlyChangedUsername() {
        when(users.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(users.existsByUsername("alice-new")).thenReturn(false);
        when(users.save(any(UserV1.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserV1 unchanged = service.patch(USER_ID, new UserV1PatchCommand(null, null));
        UserV1 changed = service.patch(USER_ID, new UserV1PatchCommand("alice-new", "Alicia"));

        assertEquals("alice", unchanged.getUsername());
        assertEquals("Alice", unchanged.getName());
        assertEquals("alice-new", changed.getUsername());
        assertEquals("Alicia", changed.getName());
        verify(users).existsByUsername("alice-new");
        verify(users, never()).existsByUsername("alice");
    }

    @Test
    void updateAndPatchAllowTheUnchangedUsername() {
        when(users.findById(USER_ID)).thenReturn(Optional.of(existingUser));
        when(users.save(any(UserV1.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserV1 updated = service.update(USER_ID, new UserV1UpdateCommand("alice", "Alice Updated"));
        UserV1 patched = service.patch(USER_ID, new UserV1PatchCommand("alice", "Alice Patched"));

        assertEquals("alice", updated.getUsername());
        assertEquals("alice", patched.getUsername());
        assertEquals("Alice Patched", patched.getName());
        verify(users, never()).existsByUsername("alice");
    }

    private UserV1RegisterCommand registerCommand(String username, String name) {
        return new UserV1RegisterCommand(username, name, Role.USER, PASSWORD);
    }
}
