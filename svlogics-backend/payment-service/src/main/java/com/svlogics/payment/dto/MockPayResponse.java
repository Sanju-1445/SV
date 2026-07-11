package com.svlogics.payment.dto;

import java.util.UUID;

public record MockPayResponse(UUID orderId, UUID courseId, String gatewayRef, String message) {}
