package com.svlogics.course.dto;

import java.util.UUID;

public record LectureResponse(UUID id, String title, String videoUrl, int durationSeconds, int position, String type, boolean isPreview) {}
