package com.svlogics.course.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSectionRequest(@NotBlank @Size(max = 200) String title, int position) {}
