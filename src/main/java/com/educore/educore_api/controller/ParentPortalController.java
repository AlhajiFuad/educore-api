package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.ParentPortalService;

@RestController
@RequestMapping("/api/schools/{schoolId}/parent")
public class ParentPortalController {

    private final ParentPortalService parentPortalService;

    public ParentPortalController(ParentPortalService parentPortalService) {
        this.parentPortalService = parentPortalService;
    }

    @GetMapping("/students")
    public ResponseEntity<List<StudentResponse>> getLinkedStudents(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getLinkedStudents(
                schoolId, userId(jwt)));
    }

    @GetMapping("/students/{studentId}")
    public ResponseEntity<ParentStudentResponse> getStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getLinkedStudent(
                schoolId, studentId, userId(jwt)));
    }

    @GetMapping("/students/{studentId}/attendance")
    public ResponseEntity<List<AttendanceResponse>> getAttendance(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getStudentAttendance(
                schoolId, studentId, userId(jwt)));
    }

    @GetMapping("/students/{studentId}/results")
    public ResponseEntity<List<AssessmentScoreResponse>> getResults(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getStudentResults(
                schoolId, studentId, userId(jwt)));
    }

    @GetMapping("/students/{studentId}/fees")
    public ResponseEntity<ParentStudentFeesResponse> getStudentFees(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getStudentFees(
                schoolId, studentId, userId(jwt)));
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
