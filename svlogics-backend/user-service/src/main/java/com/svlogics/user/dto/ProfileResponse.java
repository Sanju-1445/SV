package com.svlogics.user.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ProfileResponse(
    UUID userId,
    String name,
    String bio,
    String avatarUrl,
    String phone,
    LocalDateTime createdAt
) {}
