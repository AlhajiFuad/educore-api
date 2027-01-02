package com.educore.educore_api.controller;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.StudentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping
    public ResponseEntity<StudentResponse> createStudent(
            @PathVariable Long schoolId,
            @Valid @RequestBody CreateStudentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                studentService.createStudent(
                        schoolId, getUserId(jwt), isPlatformAdmin(jwt), request));
    }

    @PostMapping("/register")
    public ResponseEntity<StudentResponse> registerStudent(
            @PathVariable Long schoolId,
            @Valid @RequestBody RegisterStudentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                studentService.registerStudent(
                        schoolId, getUserId(jwt), isPlatformAdmin(jwt), request));
    }

    @GetMapping
    public ResponseEntity<List<StudentResponse>> getStudents(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentService.getStudents(
                schoolId, getUserId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<Page<StudentResponse>> getStudentsPage(
            @PathVariable Long schoolId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentService.getStudentsPage(
                schoolId, getUserId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<StudentResponse> getStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentService.getStudent(
                schoolId, studentId, getUserId(jwt), isPlatformAdmin(jwt)));
    }

    @PutMapping("/{studentId}")
    public ResponseEntity<StudentResponse> updateStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @Valid @RequestBody UpdateStudentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentService.updateStudent(
                schoolId, studentId, getUserId(jwt), isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/{studentId}")
    public ResponseEntity<Void> deleteStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {
        studentService.deleteStudent(
                schoolId, studentId, getUserId(jwt), isPlatformAdmin(jwt));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{studentId}/enrollments")
    public ResponseEntity<StudentEnrollmentResponse> enrollStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @Valid @RequestBody CreateStudentEnrollmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                studentService.enrollStudent(
                        schoolId, studentId, getUserId(jwt),
                        isPlatformAdmin(jwt), request));
    }

    @GetMapping("/{studentId}/enrollments")
    public ResponseEntity<List<StudentEnrollmentResponse>> getEnrollments(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentService.getEnrollments(
                schoolId, studentId, getUserId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/{studentId}/enrollments/page")
    public ResponseEntity<Page<StudentEnrollmentResponse>> getEnrollmentsPage(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @org.springframework.web.bind.annotation.RequestParam(
                    defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(
                    defaultValue = "20") int size,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(studentService.getEnrollmentsPage(
                schoolId, studentId, getUserId(jwt),
                isPlatformAdmin(jwt), page, size));
    }

    @PatchMapping("/{studentId}/enrollments/{enrollmentId}/status")
    public ResponseEntity<StudentEnrollmentResponse> updateEnrollmentStatus(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @PathVariable Long enrollmentId,
            @Valid @RequestBody UpdateStudentEnrollmentStatusRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentService.updateEnrollmentStatus(
                schoolId, studentId, enrollmentId, getUserId(jwt),
                isPlatformAdmin(jwt), request));
    }

    private Long getUserId(Jwt jwt) {
        Object userId = jwt.getClaim("userId");
        if (!(userId instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Authenticated user ID is missing.");
        }
        return ((Number) userId).longValue();
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(jwt.getClaimAsString("platformRole"));
    }
}
