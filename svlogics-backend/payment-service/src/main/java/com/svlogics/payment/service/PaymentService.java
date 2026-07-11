package com.svlogics.payment.service;

import com.svlogics.payment.domain.Order;
import com.svlogics.payment.domain.OrderStatus;
import com.svlogics.payment.domain.Transaction;
import com.svlogics.payment.dto.*;
import com.svlogics.payment.repository.OrderRepository;
import com.svlogics.payment.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final OrderRepository orderRepository;
    private final TransactionRepository transactionRepository;
    private final RestTemplate restTemplate;

    @Value("${enrollment-service.url:http://localhost:8084}")
    private String enrollmentServiceUrl;

    @Value("${internal.service-secret:CHANGE_ME_INTERNAL_SECRET}")
    private String internalSecret;

    public PaymentService(OrderRepository orderRepository,
                          TransactionRepository transactionRepository) {
        this.orderRepository = orderRepository;
        this.transactionRepository = transactionRepository;
        this.restTemplate = new RestTemplate();
    }

    public OrderResponse createOrder(UUID userId, CreateOrderRequest request) {
        Order order = Order.builder()
                .userId(userId)
                .courseId(request.courseId())
                .amount(request.amount())
                .status(OrderStatus.PENDING)
                .build();
        order = orderRepository.save(order);
        log.info("Order created: {} for user={} course={}", order.getId(), userId, request.courseId());
        return toResponse(order);
    }

    /**
     * Mock payment — simulates a successful payment.
     * In production, this would be replaced by a real gateway webhook handler.
     */
    public MockPayResponse mockPay(UUID orderId, UUID userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!order.getUserId().equals(userId)) {
            throw new RuntimeException("Order does not belong to this user");
        }
        if (order.getStatus() == OrderStatus.PAID) {
            throw new RuntimeException("Order already paid");
        }

        // 1. Mark order PAID
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);

        // 2. Create transaction record
        Transaction tx = Transaction.builder()
                .orderId(orderId)
                .gatewayRef("MOCK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .status("PAID")
                .paidAt(LocalDateTime.now())
                .build();
        transactionRepository.save(tx);

        // 3. Call enrollment-service to grant access (synchronous internal REST call)
        try {
            grantEnrollment(order.getUserId(), order.getCourseId());
            log.info("Enrollment granted for user={} course={}", order.getUserId(), order.getCourseId());
        } catch (Exception e) {
            log.error("Failed to grant enrollment for order {}: {}", orderId, e.getMessage());
            // Don't fail the payment — enrollment can be retried
        }

        return new MockPayResponse(orderId, order.getCourseId(), tx.getGatewayRef(),
                "Payment successful! You are now enrolled.");
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(UUID userId) {
        return orderRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .map(this::toResponse)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }

    private void grantEnrollment(UUID userId, UUID courseId) {
        String url = enrollmentServiceUrl + "/api/v1/enrollments/internal/grant";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Internal-Secret", internalSecret);

        Map<String, String> body = Map.of(
                "userId", userId.toString(),
                "courseId", courseId.toString()
        );

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);
        restTemplate.postForEntity(url, entity, Object.class);
    }

    private OrderResponse toResponse(Order o) {
        return new OrderResponse(o.getId(), o.getUserId(), o.getCourseId(),
                o.getAmount(), o.getStatus(), o.getCreatedAt());
    }
}
