package com.svlogics.enrollment.service;

import com.svlogics.enrollment.domain.Enrollment;
import com.svlogics.enrollment.domain.LectureProgress;
import com.svlogics.enrollment.dto.*;
import com.svlogics.enrollment.repository.EnrollmentRepository;
import com.svlogics.enrollment.repository.LectureProgressRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class EnrollmentService {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentService.class);

    private final EnrollmentRepository enrollmentRepository;
    private final LectureProgressRepository lectureProgressRepository;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             LectureProgressRepository lectureProgressRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.lectureProgressRepository = lectureProgressRepository;
    }

    /**
     * Grant enrollment — called internally by payment-service after successful payment.
     */
    public EnrollmentResponse grantEnrollment(GrantEnrollmentRequest request) {
        if (enrollmentRepository.existsByUserIdAndCourseId(request.userId(), request.courseId())) {
            // Idempotent — return existing enrollment
            return enrollmentRepository.findByUserIdAndCourseId(request.userId(), request.courseId())
                    .map(this::toResponse)
                    .orElseThrow();
        }

        Enrollment enrollment = Enrollment.builder()
                .userId(request.userId())
                .courseId(request.courseId())
                .build();

        enrollment = enrollmentRepository.save(enrollment);
        log.info("Enrollment granted: user={} course={}", request.userId(), request.courseId());
        return toResponse(enrollment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getMyEnrollments(UUID userId) {
        return enrollmentRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EnrollmentResponse getMyEnrollment(UUID userId, UUID courseId) {
        return enrollmentRepository.findByUserIdAndCourseId(userId, courseId)
                .map(this::toResponse)
                .orElseThrow(() -> new RuntimeException("Not enrolled in this course"));
    }

    @Transactional(readOnly = true)
    public boolean isEnrolled(UUID userId, UUID courseId) {
        return enrollmentRepository.existsByUserIdAndCourseId(userId, courseId);
    }

    public ProgressResponse updateProgress(UUID userId, UUID courseId, UUID lectureId,
                                           UpdateProgressRequest request) {
        Enrollment enrollment = enrollmentRepository.findByUserIdAndCourseId(userId, courseId)
                .orElseThrow(() -> new RuntimeException("Not enrolled in this course"));

        LectureProgress progress = lectureProgressRepository
                .findByEnrollmentIdAndLectureId(enrollment.getId(), lectureId)
                .orElse(LectureProgress.builder()
                        .enrollment(enrollment)
                        .lectureId(lectureId)
                        .build());

        progress.setWatchedSeconds(request.watchedSeconds());
        progress.setCompleted(request.completed());
        progress.setLastUpdated(LocalDateTime.now());

        progress = lectureProgressRepository.save(progress);
        return new ProgressResponse(progress.getLectureId(), progress.getWatchedSeconds(),
                progress.isCompleted(), progress.getLastUpdated());
    }

    private EnrollmentResponse toResponse(Enrollment e) {
        return new EnrollmentResponse(e.getId(), e.getUserId(), e.getCourseId(),
                e.getPurchasedAt(), e.getAccessExpiry());
    }
}
