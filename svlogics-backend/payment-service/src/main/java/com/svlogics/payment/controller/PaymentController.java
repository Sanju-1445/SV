package com.svlogics.payment.controller;

import com.svlogics.payment.dto.*;
import com.svlogics.payment.service.PaymentService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments", description = "Order creation and mock payment flow")
public class PaymentController {

    private final PaymentService paymentService;
    private final SecretKey secretKey;

    public PaymentController(PaymentService paymentService, @Value("${jwt.secret}") String jwtSecret) {
        this.paymentService = paymentService;
        this.secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a payment order for a course")
    public ResponseEntity<OrderResponse> createOrder(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.createOrder(extractUserId(auth), request));
    }

    @PostMapping("/orders/{orderId}/mock-pay")
    @Operation(summary = "Simulate payment success (mock only — no real gateway)")
    public ResponseEntity<MockPayResponse> mockPay(
            @RequestHeader("Authorization") String auth,
            @PathVariable UUID orderId) {
        return ResponseEntity.ok(paymentService.mockPay(orderId, extractUserId(auth)));
    }

    @GetMapping("/orders/my")
    @Operation(summary = "Get my order history")
    public ResponseEntity<List<OrderResponse>> getMyOrders(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(paymentService.getMyOrders(extractUserId(auth)));
    }

    @GetMapping("/orders/{orderId}")
    @Operation(summary = "Get order detail")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(paymentService.getOrder(orderId));
    }

    private UUID extractUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("Missing authorization");
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(authHeader.substring(7))
                    .getPayload();
            return UUID.fromString(claims.getSubject());
        } catch (Exception e) {
            throw new RuntimeException("Invalid token");
        }
    }
}
