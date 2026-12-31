package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.StudentGuardianService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/students/{studentId}/guardians")
public class StudentGuardianController {

    private final StudentGuardianService guardianService;

    public StudentGuardianController(StudentGuardianService guardianService) {
        this.guardianService = guardianService;
    }

    @PostMapping
    public ResponseEntity<StudentGuardianResponse> addGuardian(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @Valid @RequestBody CreateStudentGuardianRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                guardianService.addGuardian(
                        schoolId, studentId, userId(jwt),
                        isPlatformAdmin(jwt), request));
    }

    @GetMapping("/page")
    public ResponseEntity<Page<StudentGuardianResponse>> getGuardiansPage(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(guardianService.getGuardiansPage(
                schoolId, studentId, userId(jwt), isPlatformAdmin(jwt), page, size));
    }

    @GetMapping
    public ResponseEntity<List<StudentGuardianResponse>> getGuardians(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(guardianService.getGuardians(
                schoolId, studentId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @PutMapping("/{guardianId}")
    public ResponseEntity<StudentGuardianResponse> updateGuardian(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @PathVariable Long guardianId,
            @Valid @RequestBody UpdateStudentGuardianRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(guardianService.updateGuardian(
                schoolId, studentId, guardianId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/{guardianId}")
    public ResponseEntity<Void> removeGuardian(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @PathVariable Long guardianId,
            @AuthenticationPrincipal Jwt jwt) {

        guardianService.removeGuardian(
                schoolId, studentId, guardianId,
                userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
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

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(
                jwt.getClaimAsString("platformRole"));
    }
}