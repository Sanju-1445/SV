package com.svlogics.course.repository;

import com.svlogics.course.domain.Course;
import com.svlogics.course.domain.CourseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CourseRepository extends JpaRepository<Course, UUID> {

    Page<Course> findByStatus(CourseStatus status, Pageable pageable);

    Page<Course> findByStatusAndCategoryId(CourseStatus status, UUID categoryId, Pageable pageable);

    List<Course> findByInstructorId(UUID instructorId);

    @Query("SELECT c FROM Course c WHERE c.status = :status " +
           "AND (:categoryId IS NULL OR c.categoryId = :categoryId) " +
           "AND (:search IS NULL OR LOWER(c.title) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Course> findPublishedCourses(
            @Param("status") CourseStatus status,
            @Param("categoryId") UUID categoryId,
            @Param("search") String search,
            Pageable pageable);
}
