package com.svlogics.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateOrderRequest(@NotNull UUID courseId, @NotNull @DecimalMin("0.00") BigDecimal amount) {}
