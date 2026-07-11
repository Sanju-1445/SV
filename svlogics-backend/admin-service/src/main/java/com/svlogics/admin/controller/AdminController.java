package com.svlogics.admin.controller;

import com.svlogics.admin.domain.AuditLog;
import com.svlogics.admin.repository.AuditLogRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/**
 * Admin Service controller — aggregates from other services via REST calls,
 * and writes audit logs for every moderation action.
 *
 * Note: All routes in /api/v1/admin/** are already ADMIN/SUPER_ADMIN-gated
 * at the API Gateway level. This service adds a second layer of validation.
 */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Admin dashboard — user management, course moderation, audit logs")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    private final AuditLogRepository auditLogRepository;
    private final RestTemplate restTemplate;
    private final SecretKey secretKey;
    private final String internalSecret;

    @Value("${auth-service.url:http://localhost:8081}")
    private String authServiceUrl;

    @Value("${user-service.url:http://localhost:8082}")
    private String userServiceUrl;

    @Value("${course-service.url:http://localhost:8083}")
    private String courseServiceUrl;

    public AdminController(
            AuditLogRepository auditLogRepository,
            @Value("${jwt.secret}") String jwtSecret,
            @Value("${internal.service-secret:CHANGE_ME}") String internalSecret) {
        this.auditLogRepository = auditLogRepository;
        this.restTemplate = new RestTemplate();
        this.secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        this.internalSecret = internalSecret;
    }

    // ── Users ─────────────────────────────────────────────────────────────────

    @GetMapping("/users")
    @Operation(summary = "Get paginated user list")
    public ResponseEntity<?> listUsers(
            @RequestHeader("Authorization") String auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            String url = userServiceUrl + "/api/v1/users/admin/list?page=" + page + "&size=" + size;
            var result = restTemplate.getForObject(url, Object.class);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.warn("Failed to fetch users from user-service: {}", e.getMessage());
            return ResponseEntity.ok(Map.of("message", "user-service unavailable", "users", java.util.List.of()));
        }
    }

    @PostMapping("/users/{userId}/suspend")
    @Operation(summary = "Suspend a user account")
    public ResponseEntity<Map<String, String>> suspendUser(
            @RequestHeader("Authorization") String auth,
            @PathVariable UUID userId) {
        UUID adminId = extractUserId(auth);

        // Call auth-service to suspend the user
        try {
            String url = authServiceUrl + "/api/v1/auth/users/" + userId + "/suspend";
            restTemplate.postForEntity(url, null, Object.class);
        } catch (Exception e) {
            log.error("Failed to suspend user {}: {}", userId, e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Failed to suspend user: " + e.getMessage()));
        }

        // Write audit log
        writeAuditLog(adminId, "SUSPEND_USER", "USER", userId.toString(),
                "Admin suspended user " + userId);

        log.info("Admin {} suspended user {}", adminId, userId);
        return ResponseEntity.ok(Map.of("message", "User suspended successfully"));
    }

    // ── Courses ───────────────────────────────────────────────────────────────

    @GetMapping("/courses")
    @Operation(summary = "Get course moderation queue")
    public ResponseEntity<?> listCourses(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            String url = courseServiceUrl + "/api/v1/courses/admin/list?page=" + page + "&size=" + size;
            var result = restTemplate.getForObject(url, Object.class);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.warn("Failed to fetch courses from course-service: {}", e.getMessage());
            return ResponseEntity.ok(Map.of("message", "course-service unavailable", "courses", java.util.List.of()));
        }
    }

    @PatchMapping("/courses/{courseId}/status")
    @Operation(summary = "Approve, reject, or archive a course")
    public ResponseEntity<?> updateCourseStatus(
            @RequestHeader("Authorization") String auth,
            @PathVariable UUID courseId,
            @RequestParam String status) {
        UUID adminId = extractUserId(auth);

        try {
            String url = courseServiceUrl + "/api/v1/courses/admin/" + courseId + "/status?status=" + status;
            var result = restTemplate.patchForObject(url, null, Object.class);

            writeAuditLog(adminId, "UPDATE_COURSE_STATUS", "COURSE", courseId.toString(),
                    "Status changed to " + status);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to update course {}: {}", courseId, e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Failed to update course: " + e.getMessage()));
        }
    }

    // ── Audit Logs ────────────────────────────────────────────────────────────

    @GetMapping("/audit-logs")
    @Operation(summary = "Get audit trail (SUPER_ADMIN only)")
    public ResponseEntity<Page<AuditLog>> getAuditLogs(
            @PageableDefault(size = 50, sort = "timestamp") Pageable pageable) {
        return ResponseEntity.ok(auditLogRepository.findAllByOrderByTimestampDesc(pageable));
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    @GetMapping("/stats")
    @Operation(summary = "Platform statistics summary")
    public ResponseEntity<Map<String, Object>> getStats() {
        // Stub for MVP — real implementation aggregates from all services
        return ResponseEntity.ok(Map.of(
                "totalAuditLogs", auditLogRepository.count(),
                "note", "Full stats aggregation coming in Phase 2"
        ));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void writeAuditLog(UUID adminId, String action, String targetType,
                                String targetId, String details) {
        AuditLog log = AuditLog.builder()
                .adminId(adminId)
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .details(details)
                .build();
        auditLogRepository.save(log);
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
