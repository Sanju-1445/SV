package com.svlogics.user.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "instructor_profiles")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstructorProfile {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(length = 200)
    private String headline;

    @Column(columnDefinition = "TEXT")
    private String expertise;

    @Column(name = "payout_details_json", columnDefinition = "TEXT")
    private String payoutDetailsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
