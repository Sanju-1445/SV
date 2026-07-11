package com.svlogics.course.dto;

import java.util.UUID;

public record CategoryDto(UUID id, String name, UUID parentId) {}
