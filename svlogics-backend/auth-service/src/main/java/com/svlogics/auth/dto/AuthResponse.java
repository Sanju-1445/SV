package com.svlogics.auth.dto;

import com.svlogics.auth.domain.UserRole;
import com.svlogics.auth.domain.UserStatus;

import java.util.UUID;

public record AuthResponse(
    UUID userId,
    String email,
    UserRole role,
    UserStatus status,
    String message
) {}
