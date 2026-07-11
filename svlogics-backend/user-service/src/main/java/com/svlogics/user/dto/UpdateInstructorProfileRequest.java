package com.svlogics.user.dto;

import jakarta.validation.constraints.Size;

public record UpdateInstructorProfileRequest(
    @Size(max = 200) String headline,
    @Size(max = 2000) String expertise
) {}
