
package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.TimetableService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/classes/{classId}/timetable")
public class TimetableController {

    private final TimetableService timetableService;

    public TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @PostMapping
    public ResponseEntity<TimetableEntryResponse> create(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @Valid @RequestBody CreateTimetableEntryRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                timetableService.create(
                        schoolId, classId, userId(jwt), isPlatformAdmin(jwt), request));
    }

    @GetMapping
    public ResponseEntity<List<TimetableEntryResponse>> getAll(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(timetableService.getAll(
                schoolId, classId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<org.springframework.data.domain.Page<TimetableEntryResponse>>
            getAllPage(
                    @PathVariable Long schoolId,
                    @PathVariable Long classId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(timetableService.getAllPage(
                schoolId, classId, userId(jwt),
                isPlatformAdmin(jwt), page, size));
    }

    @PutMapping("/{entryId}")
    public ResponseEntity<TimetableEntryResponse> update(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long entryId,
            @Valid @RequestBody UpdateTimetableEntryRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(timetableService.update(
                schoolId, classId, entryId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/{entryId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @PathVariable Long entryId,
            @AuthenticationPrincipal Jwt jwt) {

        timetableService.delete(
                schoolId, classId, entryId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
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
