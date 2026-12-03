package com.example.servicea.userV1.application.command;

import com.example.servicea.auth.domain.Role;

public record UserV1RegisterCommand(String username, String name, Role role, String password) {
}
