package com.svlogics.course.dto;

import com.svlogics.course.domain.CourseStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record CourseResponse(
    UUID id,
    UUID instructorId,
    String title,
    String description,
    BigDecimal price,
    CourseStatus status,
    UUID categoryId,
    String thumbnailUrl,
    int totalLectures,
    long totalDurationSeconds,
    List<SectionResponse> sections,
    LocalDateTime createdAt
) {}
