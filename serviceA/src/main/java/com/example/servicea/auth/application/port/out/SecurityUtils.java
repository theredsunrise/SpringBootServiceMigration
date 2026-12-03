package com.example.servicea.auth.application.port.out;

import java.util.UUID;

public interface SecurityUtils {

    String hashPassword(String password);

    boolean matchPassword(String password, String hashPassword);

    UUID currentUserId();

    boolean canAccessUser(UUID targetUserId);
}
