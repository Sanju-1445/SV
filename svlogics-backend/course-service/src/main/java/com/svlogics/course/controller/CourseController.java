package com.svlogics.course.controller;

import com.svlogics.course.domain.CourseStatus;
import com.svlogics.course.dto.*;
import com.svlogics.course.service.CourseService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/courses")
@Tag(name = "Courses", description = "Course catalog, sections, lectures, and publish workflow")
public class CourseController {

    private final CourseService courseService;
    private final SecretKey secretKey;

    public CourseController(CourseService courseService, @Value("${jwt.secret}") String jwtSecret) {
        this.courseService = courseService;
        this.secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    // ── Public Browse ─────────────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "Browse published courses (public)")
    public ResponseEntity<Page<CourseResponse>> browseCourses(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(courseService.getPublishedCourses(categoryId, search, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get course detail (public)")
    public ResponseEntity<CourseResponse> getCourse(@PathVariable UUID id) {
        return ResponseEntity.ok(courseService.getCourse(id));
    }

    @GetMapping("/categories")
    @Operation(summary = "Get all categories (public)")
    public ResponseEntity<List<CategoryDto>> getCategories() {
        return ResponseEntity.ok(courseService.getCategories());
    }

    // ── Instructor ────────────────────────────────────────────────────────────

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a course (INSTRUCTOR)")
    public ResponseEntity<CourseResponse> createCourse(
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody CreateCourseRequest request) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(userId, request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update course (INSTRUCTOR, owner only)")
    public ResponseEntity<CourseResponse> updateCourse(
            @PathVariable UUID id,
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody CreateCourseRequest request) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.ok(courseService.updateCourse(id, userId, request));
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "Publish course (INSTRUCTOR, owner only)")
    public ResponseEntity<CourseResponse> publishCourse(
            @PathVariable UUID id,
            @RequestHeader("Authorization") String auth) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.ok(courseService.publishCourse(id, userId));
    }

    @PostMapping("/{id}/sections")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add section to course (INSTRUCTOR, owner only)")
    public ResponseEntity<SectionResponse> addSection(
            @PathVariable UUID id,
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody CreateSectionRequest request) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.addSection(id, userId, request));
    }

    @PostMapping("/{id}/sections/{sectionId}/lectures")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add lecture to section (INSTRUCTOR, owner only)")
    public ResponseEntity<LectureResponse> addLecture(
            @PathVariable UUID id,
            @PathVariable UUID sectionId,
            @RequestHeader("Authorization") String auth,
            @Valid @RequestBody CreateLectureRequest request) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.addLecture(id, sectionId, userId, request));
    }

    @GetMapping("/my")
    @Operation(summary = "Get my courses as instructor")
    public ResponseEntity<List<CourseResponse>> getMyCourses(@RequestHeader("Authorization") String auth) {
        UUID userId = extractUserId(auth);
        return ResponseEntity.ok(courseService.getMyCourses(userId));
    }

    // ── Admin ─────────────────────────────────────────────────────────────────

    @GetMapping("/admin/list")
    @Operation(summary = "[ADMIN] Get all courses for moderation")
    public ResponseEntity<Page<CourseResponse>> adminListCourses(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(courseService.getAllCoursesForAdmin(pageable));
    }

    @PatchMapping("/admin/{id}/status")
    @Operation(summary = "[ADMIN] Update course status (approve/archive/etc)")
    public ResponseEntity<CourseResponse> adminUpdateStatus(
            @PathVariable UUID id,
            @RequestParam CourseStatus status) {
        return ResponseEntity.ok(courseService.updateCourseStatusAdmin(id, status));
    }

    // ── Helper ────────────────────────────────────────────────────────────────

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
