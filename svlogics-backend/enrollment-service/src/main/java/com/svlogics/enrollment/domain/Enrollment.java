package com.svlogics.enrollment.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "enrollments")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Enrollment {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "course_id", nullable = false) private UUID courseId;
    @Column(name = "purchased_at", nullable = false, updatable = false)
    @Builder.Default private LocalDateTime purchasedAt = LocalDateTime.now();
    @Column(name = "access_expiry") private LocalDateTime accessExpiry;

    @OneToMany(mappedBy = "enrollment", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default private List<LectureProgress> progress = new ArrayList<>();
}
