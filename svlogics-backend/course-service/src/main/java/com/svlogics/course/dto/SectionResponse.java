package com.svlogics.course.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record SectionResponse(UUID id, String title, int position, List<LectureResponse> lectures) {}
