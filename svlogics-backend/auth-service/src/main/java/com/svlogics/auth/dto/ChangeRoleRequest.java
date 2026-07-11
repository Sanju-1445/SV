package com.svlogics.auth.dto;

import com.svlogics.auth.domain.UserRole;

import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(
    @NotNull UserRole role
) {}
