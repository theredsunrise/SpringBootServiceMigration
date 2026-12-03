package com.example.servicea.userV1.infrastructure.adapter.in.web.controller;

import com.example.servicea.auth.application.exception.CustomAuthenticationException;
import com.example.servicea.auth.application.port.in.AuthenticationUseCases;
import com.example.servicea.shared.infrastructure.adapter.in.web.model.PageWrapperResponse;
import com.example.servicea.userV1.application.port.in.UserV1UseCases;
import com.example.servicea.userV1.infrastructure.adapter.in.web.dto.*;
import com.example.servicea.userV1.infrastructure.adapter.in.web.mapper.UserV1RestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Create and manage users stored in PostgresQL DB.")
@RequiredArgsConstructor
public class UserV1Controller {
    private final AuthenticationUseCases authService;
    private final UserV1UseCases service;
    private final UserV1RestMapper mapper;

    @PostMapping
    @Operation(summary = "Register a user.")
    @SecurityRequirements
    public ResponseEntity<UserV1AuthResponse> register(@Valid @RequestBody UserV1RegisterRequest request) {
        var authenticatedUser = authService.register(mapper.toCommand(request));
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest().path("/{id}").buildAndExpand(authenticatedUser.user().getId()).toUri();
        return ResponseEntity.created(location).body(mapper.toResponse(authenticatedUser));
    }

    @PostMapping("/login")
    @Operation(summary = "Login a user.")
    @SecurityRequirements
    public ResponseEntity<UserV1AuthResponse> login(@Valid @RequestBody UserV1LoginRequest request) {
        var authenticatedUser = authService.login(mapper.toCommand(request));
        return ResponseEntity.ok(mapper.toResponse(authenticatedUser));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh authentication tokens.")
    @SecurityRequirements
    public ResponseEntity<TokensResponse> refresh(@Valid @RequestBody RefreshTokensRequest request) {
        var issuedTokens = authService.refreshTokens(mapper.toCommand(request))
                .orElseThrow(CustomAuthenticationException::invalidRefreshToken);
        return ResponseEntity.ok(mapper.toResponse(issuedTokens));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Operation(summary = "List users.")
    public PageWrapperResponse<UserV1Response> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(100) int page,
            @RequestParam(defaultValue = "20") @Min(20) @Max(100) int size,
            @RequestParam(defaultValue = "ASC") Sort.Direction sort

    ) {
        var pageable = PageRequest.of(page, size, Sort.by(sort, "id"));
        return mapper.toResponse(service.list(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@sec.canAccessUser(#id) and hasRole('USER') or hasRole('ADMIN')")
    @Operation(summary = "Get a user.")
    public UserV1Response get(@PathVariable UUID id) {
        return mapper.toResponse(service.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@sec.canAccessUser(#id) and hasRole('USER') or hasRole('ADMIN')")
    @Operation(summary = "Replace a user's mutable fields.")
    public UserV1Response update(@PathVariable UUID id, @Valid @RequestBody UserV1UpdateRequest request) {
        return mapper.toResponse(service.update(id, mapper.toCommand(request)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("@sec.canAccessUser(#id) and hasRole('USER') or hasRole('ADMIN')")
    @Operation(summary = "Update supplied user fields.")
    public UserV1Response patch(@PathVariable UUID id, @Valid @RequestBody UserV1PatchRequest request) {
        return mapper.toResponse(service.patch(id, mapper.toCommand(request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a user.")
    public UserV1Response delete(@PathVariable UUID id) {
        return mapper.toResponse(service.delete(id));
    }
}
