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

    @GetMapping("/students/page")
    public ResponseEntity<org.springframework.data.domain.Page<StudentResponse>>
            getLinkedStudentsPage(
                    @PathVariable Long schoolId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getLinkedStudentsPage(
                schoolId, userId(jwt), page, size));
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

    @GetMapping("/students/{studentId}/attendance/page")
    public ResponseEntity<org.springframework.data.domain.Page<AttendanceResponse>>
            getAttendancePage(
                    @PathVariable Long schoolId,
                    @PathVariable Long studentId,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "0") int page,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getStudentAttendancePage(
                schoolId, studentId, userId(jwt), page, size));
    }

    @GetMapping("/students/{studentId}/results/page")
    public ResponseEntity<org.springframework.data.domain.Page<AssessmentScoreResponse>>
            getResultsPage(
                    @PathVariable Long schoolId,
                    @PathVariable Long studentId,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "0") int page,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getStudentResultsPage(
                schoolId, studentId, userId(jwt), page, size));
    }

    @GetMapping("/students/{studentId}/fees/page")
    public ResponseEntity<org.springframework.data.domain.Page<ParentFeeAssignmentSummaryResponse>>
            getStudentFeesPage(
                    @PathVariable Long schoolId,
                    @PathVariable Long studentId,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "0") int page,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(parentPortalService.getStudentFeesPage(
                schoolId, studentId, userId(jwt), page, size));
    }

    @GetMapping("/students/{studentId}/fees/{assignmentId}/payments/page")
    public ResponseEntity<org.springframework.data.domain.Page<FeePaymentResponse>>
            getStudentFeePaymentsPage(
                    @PathVariable Long schoolId,
                    @PathVariable Long studentId,
                    @PathVariable Long assignmentId,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "0") int page,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                parentPortalService.getStudentFeePaymentsPage(
                        schoolId, studentId, assignmentId,
                        userId(jwt), page, size));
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
