package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.AcademicStructureService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}")
public class AcademicStructureController {

    private final AcademicStructureService service;

    public AcademicStructureController(AcademicStructureService service) {
        this.service = service;
    }

    // ACADEMIC YEARS

    @PostMapping("/academic-years")
    public ResponseEntity<AcademicYearResponse> createYear(
            @PathVariable Long schoolId,
            @Valid @RequestBody CreateAcademicYearRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                service.createYear(schoolId, userId(jwt),
                        isPlatformAdmin(jwt), request));
    }

    @GetMapping("/academic-years")
    public ResponseEntity<List<AcademicYearResponse>> getYears(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getYears(
                schoolId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/academic-years/page")
    public ResponseEntity<org.springframework.data.domain.Page<AcademicYearResponse>> getYearsPage(
            @PathVariable Long schoolId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getYearsPage(
                schoolId, userId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @PutMapping("/academic-years/{yearId}")
    public ResponseEntity<AcademicYearResponse> updateYear(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @Valid @RequestBody UpdateAcademicYearRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.updateYear(
                schoolId, yearId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @PatchMapping("/academic-years/{yearId}/activate")
    public ResponseEntity<AcademicYearResponse> activateYear(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.activateYear(
                schoolId, yearId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @DeleteMapping("/academic-years/{yearId}")
    public ResponseEntity<Void> deleteYear(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @AuthenticationPrincipal Jwt jwt) {

        service.deleteYear(
                schoolId, yearId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
    }

    // TERMS

    @PostMapping("/academic-years/{yearId}/terms")
    public ResponseEntity<AcademicTermResponse> createTerm(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @Valid @RequestBody CreateAcademicTermRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                service.createTerm(schoolId, yearId, userId(jwt),
                        isPlatformAdmin(jwt), request));
    }

    @GetMapping("/academic-years/{yearId}/terms")
    public ResponseEntity<List<AcademicTermResponse>> getTerms(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getTerms(
                schoolId, yearId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/academic-years/{yearId}/terms/page")
    public ResponseEntity<org.springframework.data.domain.Page<AcademicTermResponse>> getTermsPage(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getTermsPage(
                schoolId, yearId, userId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @PutMapping("/academic-years/{yearId}/terms/{termId}")
    public ResponseEntity<AcademicTermResponse> updateTerm(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @PathVariable Long termId,
            @Valid @RequestBody UpdateAcademicTermRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.updateTerm(
                schoolId, yearId, termId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/academic-years/{yearId}/terms/{termId}")
    public ResponseEntity<Void> deleteTerm(
            @PathVariable Long schoolId,
            @PathVariable Long yearId,
            @PathVariable Long termId,
            @AuthenticationPrincipal Jwt jwt) {

        service.deleteTerm(
                schoolId, yearId, termId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
    }

    // CLASSES

    @PostMapping("/classes")
    public ResponseEntity<SchoolClassResponse> createClass(
            @PathVariable Long schoolId,
            @Valid @RequestBody CreateSchoolClassRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                service.createClass(schoolId, userId(jwt),
                        isPlatformAdmin(jwt), request));
    }

    @GetMapping("/classes")
    public ResponseEntity<List<SchoolClassResponse>> getClasses(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getClasses(
                schoolId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/classes/page")
    public ResponseEntity<org.springframework.data.domain.Page<SchoolClassResponse>> getClassesPage(
            @PathVariable Long schoolId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getClassesPage(
            schoolId, userId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @PutMapping("/classes/{classId}")
    public ResponseEntity<SchoolClassResponse> updateClass(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @Valid @RequestBody UpdateSchoolClassRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.updateClass(
                schoolId, classId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @PutMapping("/classes/{classId}/teacher")
    public ResponseEntity<SchoolClassResponse> assignTeacher(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @Valid @RequestBody AssignClassTeacherRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.assignTeacher(
                schoolId, classId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/classes/{classId}/teacher")
    public ResponseEntity<Void> removeClassTeacher(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @AuthenticationPrincipal Jwt jwt) {

        service.removeClassTeacher(
                schoolId, classId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/classes/{classId}")
    public ResponseEntity<Void> deleteClass(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @AuthenticationPrincipal Jwt jwt) {

        service.deleteClass(
                schoolId, classId, userId(jwt), isPlatformAdmin(jwt));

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