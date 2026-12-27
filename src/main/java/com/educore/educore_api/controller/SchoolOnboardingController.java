package com.educore.educore_api.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.ApproveSchoolApplicationRequest;
import com.educore.educore_api.dto.RejectSchoolApplicationRequest;
import com.educore.educore_api.dto.SchoolOnboardingApplicationResponse;
import com.educore.educore_api.dto.SchoolOnboardingRequest;
import com.educore.educore_api.enums.SchoolOnboardingStatus;
import com.educore.educore_api.service.SchoolOnboardingService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/onboarding/applications")
@Validated
public class SchoolOnboardingController {

    private final SchoolOnboardingService onboardingService;

    public SchoolOnboardingController(
            SchoolOnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @PostMapping
    public ResponseEntity<SchoolOnboardingApplicationResponse> submit(
            @Valid @RequestBody SchoolOnboardingRequest request) {

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(onboardingService.submitApplication(request));
    }

    @GetMapping
    public Page<SchoolOnboardingApplicationResponse> getApplications(
            @RequestParam(defaultValue = "PENDING")
            SchoolOnboardingStatus status,
            @PageableDefault(size = 20)
            Pageable pageable) {

        return onboardingService.getApplications(status, pageable);
    }

    @PostMapping("/{id}/approve")
    public SchoolOnboardingApplicationResponse approve(
            @PathVariable Long id,
            @Valid @RequestBody(required = false)
            ApproveSchoolApplicationRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return onboardingService.approveApplication(
            id,
            getUserId(jwt),
            request
        );
    }

    @PostMapping("/{id}/reject")
    public SchoolOnboardingApplicationResponse reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectSchoolApplicationRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return onboardingService.rejectApplication(
            id,
            getUserId(jwt),
            request.reason()
        );
    }

    private Long getUserId(Jwt jwt) {
        Object userId = jwt.getClaim("userId");

        if (!(userId instanceof Number number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "User ID is missing from the access token."
            );
        }

        return number.longValue();
    }
}