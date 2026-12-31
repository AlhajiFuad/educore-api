package com.educore.educore_api.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.StudentAcademicProgressResponse;
import com.educore.educore_api.service.StudentProgressService;

@RestController
@RequestMapping("/api/schools/{schoolId}")
public class StudentProgressController {

    private final StudentProgressService progressService;

    public StudentProgressController(StudentProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping("/student/progress")
    public StudentAcademicProgressResponse getMyProgress(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return progressService.getMyProgress(schoolId, userId(jwt));
    }

    @GetMapping("/parent/students/{studentId}/progress")
    public StudentAcademicProgressResponse getParentStudentProgress(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return progressService.getParentStudentProgress(
                schoolId, studentId, userId(jwt));
    }

    private Long userId(Jwt jwt) {
        Object id = jwt.getClaim("userId");

        if (!(id instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user ID is missing.");
        }

        return ((Number) id).longValue();
    }
}
