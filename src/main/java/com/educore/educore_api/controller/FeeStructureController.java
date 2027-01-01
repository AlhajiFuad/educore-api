package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.FeeStructureService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/fee-structures")
public class FeeStructureController {

    private final FeeStructureService service;

    public FeeStructureController(FeeStructureService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<FeeStructureResponse> create(
            @PathVariable Long schoolId,
            @Valid @RequestBody FeeStructureRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
            service.create(schoolId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @GetMapping
    public ResponseEntity<List<FeeStructureResponse>> getAll(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getAll(
            schoolId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/page")
    public ResponseEntity<org.springframework.data.domain.Page<FeeStructureResponse>>
            getAllPage(
                    @PathVariable Long schoolId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getAllPage(
                schoolId, userId(jwt), isPlatformAdmin(jwt), page, size));
    }

    @GetMapping("/classes/{classId}/page")
    public ResponseEntity<org.springframework.data.domain.Page<FeeStructureResponse>>
            getByClassPage(
                    @PathVariable Long schoolId,
                    @PathVariable Long classId,
                    @RequestParam(defaultValue = "0") int page,
                    @RequestParam(defaultValue = "20") int size,
                    @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getByClassPage(
                schoolId, classId, userId(jwt),
                isPlatformAdmin(jwt), page, size));
    }

    @GetMapping("/classes/{classId}")
    public ResponseEntity<List<FeeStructureResponse>> getByClass(
            @PathVariable Long schoolId,
            @PathVariable Long classId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getByClass(
            schoolId, classId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @PutMapping("/{feeId}")
    public ResponseEntity<FeeStructureResponse> update(
            @PathVariable Long schoolId,
            @PathVariable Long feeId,
            @Valid @RequestBody FeeStructureRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.update(
            schoolId, feeId, userId(jwt),
            isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/{feeId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long schoolId,
            @PathVariable Long feeId,
            @AuthenticationPrincipal Jwt jwt) {

        service.delete(
            schoolId, feeId, userId(jwt), isPlatformAdmin(jwt));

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