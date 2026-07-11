package com.svlogics.enrollment.controller;

import com.svlogics.enrollment.dto.*;
import com.svlogics.enrollment.service.EnrollmentService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/enrollments")
@Tag(name = "Enrollments", description = "Course enrollment and progress tracking")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final SecretKey secretKey;
    private final String internalSecret;

    public EnrollmentController(
            EnrollmentService enrollmentService,
            @Value("${jwt.secret}") String jwtSecret,
            @Value("${internal.service-secret:CHANGE_ME}") String internalSecret) {
        this.enrollmentService = enrollmentService;
        this.secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.internalSecret = internalSecret;
    }

    @GetMapping("/my")
    @Operation(summary = "Get my enrolled courses")
    public ResponseEntity<List<EnrollmentResponse>> getMyEnrollments(
            @RequestHeader("Authorization") String auth) {
        return ResponseEntity.ok(enrollmentService.getMyEnrollments(extractUserId(auth)));
    }

    @GetMapping("/my/{courseId}")
    @Operation(summary = "Get enrollment detail for a specific course")
    public ResponseEntity<EnrollmentResponse> getMyEnrollment(
            @RequestHeader("Authorization") String auth,
            @PathVariable UUID courseId) {
        return ResponseEntity.ok(enrollmentService.getMyEnrollment(extractUserId(auth), courseId));
    }

    @GetMapping("/check/{courseId}")
    @Operation(summary = "Check if current user is enrolled in a course")
    public ResponseEntity<Map<String, Boolean>> checkEnrollment(
            @RequestHeader("Authorization") String auth,
            @PathVariable UUID courseId) {
        boolean enrolled = enrollmentService.isEnrolled(extractUserId(auth), courseId);
        return ResponseEntity.ok(Map.of("enrolled", enrolled));
    }

    @PutMapping("/my/{courseId}/lectures/{lectureId}/progress")
    @Operation(summary = "Update lecture progress")
    public ResponseEntity<ProgressResponse> updateProgress(
            @RequestHeader("Authorization") String auth,
            @PathVariable UUID courseId,
            @PathVariable UUID lectureId,
            @Valid @RequestBody UpdateProgressRequest request) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.ok(enrollmentService.updateProgress(userId, courseId, lectureId, request));
    }

    @PostMapping("/internal/grant")
    @Operation(summary = "[INTERNAL] Grant enrollment after payment — called by payment-service only")
    public ResponseEntity<EnrollmentResponse> grantEnrollment(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody GrantEnrollmentRequest request) {
        if (!internalSecret.equals(secret)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(enrollmentService.grantEnrollment(request));
    }

    private UUID extractUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("Missing authorization");
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(authHeader.substring(7))
                    .getPayload();
            return UUID.fromString(claims.getSubject());
        } catch (Exception e) {
            throw new RuntimeException("Invalid token");
        }
    }
}
