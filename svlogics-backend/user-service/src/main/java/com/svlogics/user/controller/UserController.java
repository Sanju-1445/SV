package com.svlogics.user.controller;

import com.svlogics.user.dto.*;
import com.svlogics.user.security.JwtUtil;
import com.svlogics.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "User and instructor profile management")
public class UserController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    public UserController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/me")
    @Operation(summary = "Get my profile")
    public ResponseEntity<ProfileResponse> getMyProfile(
            @RequestHeader("Authorization") String authHeader) {
        UUID userId = extractUserId(authHeader);
        return ResponseEntity.ok(userService.getProfile(userId));
    }

    @PutMapping("/me")
    @Operation(summary = "Update my profile")
    public ResponseEntity<ProfileResponse> updateMyProfile(
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody UpdateProfileRequest request) {
        UUID userId = extractUserId(authHeader);
        return ResponseEntity.ok(userService.upsertProfile(userId, request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user's public profile")
    public ResponseEntity<ProfileResponse> getProfile(@PathVariable UUID id) {
        return ResponseEntity.ok(userService.getProfile(id));
    }

    @GetMapping("/instructors/{id}")
    @Operation(summary = "Get instructor's public profile")
    public ResponseEntity<InstructorProfileResponse> getInstructorProfile(@PathVariable UUID id) {
        return ResponseEntity.ok(userService.getInstructorProfile(id));
    }

    @PutMapping("/instructors/me")
    @Operation(summary = "Update my instructor profile (INSTRUCTOR role required)")
    public ResponseEntity<InstructorProfileResponse> updateInstructorProfile(
            @RequestHeader("Authorization") String authHeader,
            @Valid @RequestBody UpdateInstructorProfileRequest request) {
        UUID userId = extractUserId(authHeader);
        String role = jwtUtil.extractRole(authHeader);
        if (!"INSTRUCTOR".equals(role) && !"ADMIN".equals(role) && !"SUPER_ADMIN".equals(role)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(userService.upsertInstructorProfile(userId, request));
    }

    @PostMapping("/internal/create")
    @Operation(summary = "[INTERNAL] Create profile after user registration")
    public ResponseEntity<ProfileResponse> createProfile(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestParam UUID userId,
            @RequestParam String name) {
        // Internal endpoint — validated by gateway or internal secret
        return ResponseEntity.ok(userService.createProfile(userId, name));
    }

    private UUID extractUserId(String authHeader) {
        UUID userId = jwtUtil.extractUserId(authHeader);
        if (userId == null) {
            throw new RuntimeException("Invalid or missing authentication");
        }
        return userId;
    }
}
