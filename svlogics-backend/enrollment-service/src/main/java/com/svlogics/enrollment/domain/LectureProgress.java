package com.svlogics.enrollment.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "lecture_progress")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LectureProgress {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enrollment_id", nullable = false) private Enrollment enrollment;
    @Column(name = "lecture_id", nullable = false) private UUID lectureId;
    @Column(name = "watched_seconds") @Builder.Default private int watchedSeconds = 0;
    @Column(nullable = false) @Builder.Default private boolean completed = false;
    @Column(name = "last_updated") @Builder.Default private LocalDateTime lastUpdated = LocalDateTime.now();
}
