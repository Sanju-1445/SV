package com.svlogics.enrollment.dto;

import java.util.UUID;
public record GrantEnrollmentRequest(UUID userId, UUID courseId) {}
