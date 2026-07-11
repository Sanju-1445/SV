package com.svlogics.user.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
    @Size(max = 100) String name,
    @Size(max = 2000) String bio,
    @Size(max = 500) String avatarUrl,
    @Size(max = 20) String phone
) {}
