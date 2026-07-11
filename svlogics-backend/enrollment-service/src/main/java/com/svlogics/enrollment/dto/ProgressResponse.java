package com.svlogics.enrollment.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ProgressResponse(UUID lectureId, int watchedSeconds, boolean completed, LocalDateTime lastUpdated) {}
