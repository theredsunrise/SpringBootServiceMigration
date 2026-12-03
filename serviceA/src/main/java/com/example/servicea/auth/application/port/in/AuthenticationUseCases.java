package com.example.servicea.auth.application.port.in;

import com.example.servicea.auth.application.command.UserV1LoginCommand;
import com.example.servicea.auth.application.command.RefreshTokensCommand;
import com.example.servicea.auth.application.model.AuthenticatedUser;
import com.example.servicea.auth.application.model.IssuedTokens;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;

import java.util.Optional;

public interface AuthenticationUseCases {
    AuthenticatedUser register(UserV1RegisterCommand command);
    AuthenticatedUser login(UserV1LoginCommand command);
    Optional<IssuedTokens> refreshTokens(RefreshTokensCommand command);
}
