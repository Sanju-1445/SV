package com.svlogics.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateLectureRequest(
    @NotBlank @Size(max = 200) String title,
    String videoUrl,
    int durationSeconds,
    int position,
    boolean isPreview
) {}
