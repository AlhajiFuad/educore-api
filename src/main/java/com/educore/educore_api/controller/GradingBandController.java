
package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.GradingBandService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/grading-bands")
public class GradingBandController {

    private final GradingBandService service;

    public GradingBandController(GradingBandService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<GradingBandResponse> create(
            @PathVariable Long schoolId,
            @Valid @RequestBody GradingBandRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            service.create(schoolId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @GetMapping
    public ResponseEntity<List<GradingBandResponse>> getAll(
            @PathVariable Long schoolId) {
        return ResponseEntity.ok(service.getAll(schoolId));
    }

    @PutMapping("/{bandId}")
    public ResponseEntity<GradingBandResponse> update(
            @PathVariable Long schoolId,
            @PathVariable Long bandId,
            @Valid @RequestBody GradingBandRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.update(
            schoolId, bandId, userId(jwt),
            isPlatformAdmin(jwt), request));
    }

    @DeleteMapping("/{bandId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long schoolId,
            @PathVariable Long bandId,
            @AuthenticationPrincipal Jwt jwt) {
        service.delete(
            schoolId, bandId, userId(jwt), isPlatformAdmin(jwt));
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
