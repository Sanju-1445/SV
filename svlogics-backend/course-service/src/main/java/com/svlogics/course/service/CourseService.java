package com.svlogics.course.service;

import com.svlogics.course.domain.*;
import com.svlogics.course.dto.*;
import com.svlogics.course.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final LectureRepository lectureRepository;
    private final CategoryRepository categoryRepository;

    public CourseService(CourseRepository courseRepository,
                         SectionRepository sectionRepository,
                         LectureRepository lectureRepository,
                         CategoryRepository categoryRepository) {
        this.courseRepository = courseRepository;
        this.sectionRepository = sectionRepository;
        this.lectureRepository = lectureRepository;
        this.categoryRepository = categoryRepository;
    }

    // ── Browse ────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<CourseResponse> getPublishedCourses(UUID categoryId, String search, Pageable pageable) {
        return courseRepository.findPublishedCourses(CourseStatus.PUBLISHED, categoryId, search, pageable)
                .map(this::toCourseResponse);
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourse(UUID courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found: " + courseId));
        return toCourseResponse(course);
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getMyCourses(UUID instructorId) {
        return courseRepository.findByInstructorId(instructorId).stream()
                .map(this::toCourseResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> getCategories() {
        return categoryRepository.findAll().stream()
                .map(c -> new CategoryDto(c.getId(), c.getName(), c.getParentId()))
                .toList();
    }

    // ── Create / Update ───────────────────────────────────────────────────────

    public CourseResponse createCourse(UUID instructorId, CreateCourseRequest request) {
        Course course = Course.builder()
                .instructorId(instructorId)
                .title(request.title())
                .description(request.description())
                .price(request.price())
                .categoryId(request.categoryId())
                .thumbnailUrl(request.thumbnailUrl())
                .status(CourseStatus.DRAFT)
                .build();
        return toCourseResponse(courseRepository.save(course));
    }

    public CourseResponse updateCourse(UUID courseId, UUID instructorId, CreateCourseRequest request) {
        Course course = findCourseForInstructor(courseId, instructorId);
        if (request.title() != null) course.setTitle(request.title());
        if (request.description() != null) course.setDescription(request.description());
        if (request.price() != null) course.setPrice(request.price());
        if (request.categoryId() != null) course.setCategoryId(request.categoryId());
        if (request.thumbnailUrl() != null) course.setThumbnailUrl(request.thumbnailUrl());
        return toCourseResponse(courseRepository.save(course));
    }

    public CourseResponse publishCourse(UUID courseId, UUID instructorId) {
        Course course = findCourseForInstructor(courseId, instructorId);
        if (course.getStatus() == CourseStatus.PUBLISHED) {
            throw new RuntimeException("Course is already published");
        }
        // For MVP: direct DRAFT → PUBLISHED (no admin review step)
        course.setStatus(CourseStatus.PUBLISHED);
        return toCourseResponse(courseRepository.save(course));
    }

    // ── Section & Lecture ─────────────────────────────────────────────────────

    public SectionResponse addSection(UUID courseId, UUID instructorId, CreateSectionRequest request) {
        Course course = findCourseForInstructor(courseId, instructorId);
        Section section = Section.builder()
                .course(course)
                .title(request.title())
                .position(request.position())
                .build();
        return toSectionResponse(sectionRepository.save(section));
    }

    public LectureResponse addLecture(UUID courseId, UUID sectionId, UUID instructorId, CreateLectureRequest request) {
        // Verify ownership
        findCourseForInstructor(courseId, instructorId);
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new RuntimeException("Section not found"));

        Lecture lecture = Lecture.builder()
                .section(section)
                .title(request.title())
                .videoUrl(request.videoUrl())
                .durationSeconds(request.durationSeconds())
                .position(request.position())
                .isPreview(request.isPreview())
                .build();

        Lecture saved = lectureRepository.save(lecture);

        // Update course totals
        Course course = section.getCourse();
        if (course == null) {
            course = courseRepository.findById(courseId).orElseThrow();
        }
        course.setTotalLectures(course.getTotalLectures() + 1);
        course.setTotalDurationSeconds(course.getTotalDurationSeconds() + request.durationSeconds());
        courseRepository.save(course);

        return toLectureResponse(saved);
    }

    // ── Admin ─────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<CourseResponse> getAllCoursesForAdmin(Pageable pageable) {
        return courseRepository.findAll(pageable).map(this::toCourseResponse);
    }

    public CourseResponse updateCourseStatusAdmin(UUID courseId, CourseStatus newStatus) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        course.setStatus(newStatus);
        return toCourseResponse(courseRepository.save(course));
    }

    // ── Mappers ───────────────────────────────────────────────────────────────

    private Course findCourseForInstructor(UUID courseId, UUID instructorId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        if (!course.getInstructorId().equals(instructorId)) {
            throw new RuntimeException("Access denied: not course owner");
        }
        return course;
    }

    private CourseResponse toCourseResponse(Course c) {
        List<SectionResponse> sections = c.getSections() != null
                ? c.getSections().stream().map(this::toSectionResponse).toList()
                : List.of();
        return new CourseResponse(c.getId(), c.getInstructorId(), c.getTitle(), c.getDescription(),
                c.getPrice(), c.getStatus(), c.getCategoryId(), c.getThumbnailUrl(),
                c.getTotalLectures(), c.getTotalDurationSeconds(), sections, c.getCreatedAt());
    }

    private SectionResponse toSectionResponse(Section s) {
        List<LectureResponse> lectures = s.getLectures() != null
                ? s.getLectures().stream().map(this::toLectureResponse).toList()
                : List.of();
        return new SectionResponse(s.getId(), s.getTitle(), s.getPosition(), lectures);
    }

    private LectureResponse toLectureResponse(Lecture l) {
        return new LectureResponse(l.getId(), l.getTitle(), l.getVideoUrl(),
                l.getDurationSeconds(), l.getPosition(), l.getType(), l.isPreview());
    }
}
