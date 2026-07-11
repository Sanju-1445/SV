package com.svlogics.enrollment.repository;

import com.svlogics.enrollment.domain.LectureProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface LectureProgressRepository extends JpaRepository<LectureProgress, UUID> {
    Optional<LectureProgress> findByEnrollmentIdAndLectureId(UUID enrollmentId, UUID lectureId);
}
