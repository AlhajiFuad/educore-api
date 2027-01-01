
package com.educore.educore_api.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.AttendanceService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/classes/{classId}/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    public ResponseEntity<List<AttendanceResponse>> record(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @Valid @RequestBody BulkAttendanceRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            attendanceService.recordAttendance(
                schoolId, classId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @GetMapping
    public ResponseEntity<List<AttendanceResponse>> get(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(attendanceService.getAttendance(
            schoolId, classId, date, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<Page<AttendanceResponse>> getPage(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            @PageableDefault(
                    size = 20,
                    sort = "studentEnrollment.student.admissionNumber")
            Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(attendanceService.getAttendancePage(
                schoolId, classId, date, userId(jwt),
                isPlatformAdmin(jwt),
                pageable.getPageNumber(), pageable.getPageSize()));
    }

    @PutMapping("/{attendanceId}")
    public ResponseEntity<AttendanceResponse> update(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long attendanceId,
            @Valid @RequestBody UpdateAttendanceRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(attendanceService.updateAttendance(
            schoolId, classId, attendanceId, userId(jwt),
            isPlatformAdmin(jwt), request));
    }

    private Long userId(Jwt jwt) {
        Object id = jwt.getClaim("userId");

        if (!(id instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Authenticated user ID is missing.");
        }

        return ((Number) id).longValue();
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(jwt.getClaimAsString("platformRole"));
    }
}
