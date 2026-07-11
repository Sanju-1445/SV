package com.svlogics.course.dto;

import com.svlogics.course.domain.CourseStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateCourseRequest(
    @NotBlank @Size(max = 200) String title,
    @Size(max = 5000) String description,
    @NotNull @DecimalMin("0.00") BigDecimal price,
    UUID categoryId,
    String thumbnailUrl
) {}
