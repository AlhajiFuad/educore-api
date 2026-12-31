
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

import com.educore.educore_api.dto.StudentFeeAssignmentRequest;
import com.educore.educore_api.dto.StudentFeeAssignmentResponse;
import com.educore.educore_api.service.StudentFeeAssignmentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/fee-assignments")
public class StudentFeeAssignmentController {

    private final StudentFeeAssignmentService service;

    public StudentFeeAssignmentController(StudentFeeAssignmentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<StudentFeeAssignmentResponse> create(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody StudentFeeAssignmentRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(
                        schoolId,
                        userId(jwt),
                        isPlatformAdmin(jwt),
                        request));
    }

    @GetMapping
    public List<StudentFeeAssignmentResponse> getAll(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getAll(
                schoolId, userId(jwt), isPlatformAdmin(jwt));
    }

    @GetMapping("/page")
    public Page<StudentFeeAssignmentResponse> getAllPage(
            @PathVariable Long schoolId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        return service.getAllPage(
                schoolId, userId(jwt), isPlatformAdmin(jwt), pageable);
    }

    @GetMapping("/students/{studentId}/page")
    public Page<StudentFeeAssignmentResponse> getByStudentPage(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        return service.getByStudentPage(
                schoolId, studentId, userId(jwt), isPlatformAdmin(jwt), pageable);
    }

    @GetMapping("/students/{studentId}")
    public List<StudentFeeAssignmentResponse> getByStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getByStudent(
                schoolId, studentId, userId(jwt), isPlatformAdmin(jwt));
    }

    @PutMapping("/{assignmentId}")
    public StudentFeeAssignmentResponse update(
            @PathVariable Long schoolId,
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody StudentFeeAssignmentRequest request) {

        return service.update(
                schoolId,
                assignmentId,
                userId(jwt),
                isPlatformAdmin(jwt),
                request);
    }

    @DeleteMapping("/{assignmentId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long schoolId,
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal Jwt jwt) {

        service.delete(
                schoolId, assignmentId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
    }

    private Long userId(Jwt jwt) {
        return jwt.getClaim("userId");
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(jwt.getClaimAsString("platformRole"));
    }
}
