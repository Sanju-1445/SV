package com.svlogics.admin.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity @Table(name = "audit_logs")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(name = "admin_id", nullable = false) private UUID adminId;
    @Column(nullable = false, length = 100) private String action;
    @Column(name = "target_type", nullable = false, length = 50) private String targetType;
    @Column(name = "target_id", length = 255) private String targetId;
    @Column(columnDefinition = "TEXT") private String details;
    @Column(nullable = false, updatable = false)
    @Builder.Default private LocalDateTime timestamp = LocalDateTime.now();
}
