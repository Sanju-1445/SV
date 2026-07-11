package com.svlogics.user.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record InstructorProfileResponse(
    UUID userId,
    String name,
    String bio,
    String avatarUrl,
    String headline,
    String expertise,
    LocalDateTime createdAt
) {}
