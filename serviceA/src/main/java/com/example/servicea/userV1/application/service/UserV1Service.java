package com.example.servicea.userV1.application.service;

import com.example.servicea.auth.application.port.out.SecurityUtils;
import com.example.servicea.shared.exception.UserV1NotFoundException;
import com.example.servicea.shared.exception.UsernameConflictException;
import com.example.servicea.shared.infrastructure.adapter.in.web.model.PageWrapper;
import com.example.servicea.userV1.application.command.UserV1PatchCommand;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import com.example.servicea.userV1.application.command.UserV1UpdateCommand;
import com.example.servicea.userV1.application.port.in.UserV1UseCases;
import com.example.servicea.userV1.application.port.out.UserV1PersistencePort;
import com.example.servicea.userV1.domain.UserV1;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

@RequiredArgsConstructor
public class UserV1Service implements UserV1UseCases {

    private final SecurityUtils securityUtils;
    private final UserV1PersistencePort users;

    @Override
    public UserV1 create(UserV1RegisterCommand command) {
        ensureUsernameAvailable(command.username());
        return users.create(UserV1.create(
                command.username(),
                command.name(),
                command.role(),
                securityUtils.hashPassword(command.password())
        ));
    }

    @Override
    public UserV1 save(UserV1 user) {
        return users.save(user);
    }

    @Override
    public UserV1 get(UUID id) {
        return users.findById(id).orElseThrow(() -> new UserV1NotFoundException(id));
    }

    @Override
    public UserV1 get(String username) {
        return users.findByUsername(username).orElseThrow((() -> new UserV1NotFoundException(username)));
    }

    @Override
    public PageWrapper<UserV1> list(Pageable pageable) {
        return users.findAll(pageable);
    }

    @Override
    public UserV1 update(UUID id, UserV1UpdateCommand command) {
        UserV1 current = get(id);
        ensureUsernameAvailableIfChanged(current.getUsername(), command.username());
        return users.save(current.change(command.username(), command.name()));
    }

    @Override
    public UserV1 patch(UUID id, UserV1PatchCommand command) {
        UserV1 current = get(id);
        String nextUsername = command.username() == null ? current.getUsername() : command.username();
        String nextName = command.name() == null ? current.getName() : command.name();
        ensureUsernameAvailableIfChanged(current.getUsername(), nextUsername);
        return users.save(current.change(nextUsername, nextName));
    }

    @Override
    public UserV1 delete(UUID id) {
        UserV1 user = get(id);
        users.delete(user);
        return user;
    }

    private void ensureUsernameAvailable(String username) {
        if (users.existsByUsername(username)) throw new UsernameConflictException(username);
    }

    private void ensureUsernameAvailableIfChanged(String currentUsername, String nextUsername) {
        if (!currentUsername.equals(nextUsername)) {
            ensureUsernameAvailable(nextUsername);
        }
    }
}
