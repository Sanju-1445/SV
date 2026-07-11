package com.svlogics.payment.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "transactions")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "order_id", nullable = false) private UUID orderId;
    @Column(name = "gateway_ref", length = 200) private String gatewayRef;
    @Column(nullable = false, length = 50) private String status;
    @Column(name = "paid_at") private LocalDateTime paidAt;
}
