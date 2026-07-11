package com.svlogics.course.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "lectures")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Lecture {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "section_id", nullable = false)
    private Section section;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "video_url", length = 1000)
    private String videoUrl;

    @Column(name = "duration_seconds")
    @Builder.Default
    private int durationSeconds = 0;

    @Column(nullable = false)
    @Builder.Default
    private int position = 0;

    @Column(nullable = false, length = 50)
    @Builder.Default
    private String type = "VIDEO";

    @Column(name = "is_preview")
    @Builder.Default
    private boolean isPreview = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
