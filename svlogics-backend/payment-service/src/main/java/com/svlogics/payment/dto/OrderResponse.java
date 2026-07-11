package com.svlogics.payment.dto;

import com.svlogics.payment.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderResponse(UUID id, UUID userId, UUID courseId, BigDecimal amount, OrderStatus status, LocalDateTime createdAt) {}
