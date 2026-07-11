package com.svlogics.enrollment.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record EnrollmentResponse(UUID id, UUID userId, UUID courseId, LocalDateTime purchasedAt, LocalDateTime accessExpiry) {}
