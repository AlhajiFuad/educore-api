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

import com.educore.educore_api.dto.CreateTeacherRequest;
import com.educore.educore_api.dto.TeacherResponse;
import com.educore.educore_api.dto.UpdateTeacherRequest;
import com.educore.educore_api.service.TeacherService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/teachers")
public class TeacherController {

    private final TeacherService teacherService;

    public TeacherController(TeacherService teacherService) {
        this.teacherService = teacherService;
    }

    @PostMapping
    public ResponseEntity<TeacherResponse> createTeacher(
            @PathVariable Long schoolId,
            @Valid @RequestBody CreateTeacherRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                teacherService.createTeacher(
                        schoolId,
                        getUserId(jwt),
                        isPlatformAdmin(jwt),
                        request));
    }

    @GetMapping
    public ResponseEntity<List<TeacherResponse>> getTeachers(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                teacherService.getTeachers(
                        schoolId,
                        getUserId(jwt),
                        isPlatformAdmin(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<Page<TeacherResponse>> getTeachersPage(
            @PathVariable Long schoolId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(teacherService.getTeachersPage(
                schoolId, getUserId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @GetMapping("/{teacherId}")
    public ResponseEntity<TeacherResponse> getTeacher(
            @PathVariable Long schoolId,
            @PathVariable Long teacherId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                teacherService.getTeacher(
                        schoolId,
                        teacherId,
                        getUserId(jwt),
                        isPlatformAdmin(jwt)));
    }

    @PutMapping("/{teacherId}")
    public ResponseEntity<TeacherResponse> updateTeacher(
            @PathVariable Long schoolId,
            @PathVariable Long teacherId,
            @Valid @RequestBody UpdateTeacherRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                teacherService.updateTeacher(
                        schoolId,
                        teacherId,
                        getUserId(jwt),
                        isPlatformAdmin(jwt),
                        request));
    }

    @DeleteMapping("/{teacherId}")
    public ResponseEntity<Void> deleteTeacher(
            @PathVariable Long schoolId,
            @PathVariable Long teacherId,
            @AuthenticationPrincipal Jwt jwt) {

        teacherService.deleteTeacher(
                schoolId,
                teacherId,
                getUserId(jwt),
                isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
    }

    private Long getUserId(Jwt jwt) {

        Object userId = jwt.getClaim("userId");

        if (!(userId instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user ID is missing.");
        }

        return ((Number) userId).longValue();
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(
                jwt.getClaimAsString("platformRole"));
    }
}