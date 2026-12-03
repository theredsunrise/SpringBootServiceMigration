package com.example.servicea.userV1.infrastructure.adapter.in.web.mapper;

import com.example.servicea.auth.application.command.RefreshTokensCommand;
import com.example.servicea.auth.application.command.UserV1LoginCommand;
import com.example.servicea.auth.application.model.AuthenticatedUser;
import com.example.servicea.auth.application.model.IssuedTokens;
import com.example.servicea.shared.infrastructure.adapter.in.web.model.PageWrapper;
import com.example.servicea.shared.infrastructure.adapter.in.web.model.PageWrapperResponse;
import com.example.servicea.userV1.application.command.UserV1PatchCommand;
import com.example.servicea.userV1.application.command.UserV1RegisterCommand;
import com.example.servicea.userV1.application.command.UserV1UpdateCommand;
import com.example.servicea.userV1.domain.UserV1;
import com.example.servicea.userV1.infrastructure.adapter.in.web.dto.*;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserV1RestMapper {
    UserV1LoginCommand toCommand(UserV1LoginRequest request);

    RefreshTokensCommand toCommand(RefreshTokensRequest request);

    UserV1RegisterCommand toCommand(UserV1RegisterRequest request);

    UserV1UpdateCommand toCommand(UserV1UpdateRequest request);

    UserV1PatchCommand toCommand(UserV1PatchRequest request);

    UserV1Response toResponse(UserV1 user);

    TokensResponse toResponse(IssuedTokens tokens);

    UserV1AuthResponse toResponse(AuthenticatedUser user);

    PageWrapperResponse<UserV1Response> toResponse(PageWrapper<UserV1> page);
}
