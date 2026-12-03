package com.example.servicea.userV1.application.port.in;

import com.example.servicea.shared.infrastructure.adapter.in.web.model.PageWrapper;
import com.example.servicea.userV1.application.command.UserV1PatchCommand;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import com.example.servicea.userV1.application.command.UserV1UpdateCommand;
import com.example.servicea.userV1.domain.UserV1;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserV1UseCases {
    UserV1 create(UserV1RegisterCommand command);

    UserV1 save(UserV1 user);

    PageWrapper<UserV1> list(Pageable pageable);

    UserV1 get(UUID id);

    UserV1 get(String username);

    UserV1 update(UUID id, UserV1UpdateCommand command);

    UserV1 patch(UUID id, UserV1PatchCommand command);

    UserV1 delete(UUID id);
}
