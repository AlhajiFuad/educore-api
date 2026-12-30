package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.service.FeePaymentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/schools/{schoolId}/payments")
public class FeePaymentController {

    private final FeePaymentService service;

    public FeePaymentController(FeePaymentService service) {
        this.service = service;
    }

    @PostMapping("/assignments/{assignmentId}")
    public ResponseEntity<FeePaymentResponse> recordPayment(
            @PathVariable Long schoolId,
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RecordFeePaymentRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.recordPayment(
                        schoolId,
                        assignmentId,
                        userId(jwt),
                        isPlatformAdmin(jwt),
                        request));
    }

    @GetMapping
    public List<FeePaymentResponse> getAll(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getAll(
                schoolId, userId(jwt), isPlatformAdmin(jwt));
    }

    @GetMapping("/assignments/{assignmentId}")
    public List<FeePaymentResponse> getByAssignment(
            @PathVariable Long schoolId,
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getByAssignment(
                schoolId,
                assignmentId,
                userId(jwt),
                isPlatformAdmin(jwt));
    }

    @GetMapping("/students/{studentId}")
    public List<FeePaymentResponse> getByStudent(
            @PathVariable Long schoolId,
            @PathVariable Long studentId,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getByStudent(
                schoolId, studentId, userId(jwt), isPlatformAdmin(jwt));
    }

    @GetMapping("/assignments/{assignmentId}/balance")
    public FeeBalanceResponse getBalance(
            @PathVariable Long schoolId,
            @PathVariable Long assignmentId,
            @AuthenticationPrincipal Jwt jwt) {

        return service.getBalance(
                schoolId,
                assignmentId,
                userId(jwt),
                isPlatformAdmin(jwt));
    }

    @PostMapping("/{paymentId}/void")
    public FeePaymentResponse voidPayment(
            @PathVariable Long schoolId,
            @PathVariable Long paymentId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody VoidPaymentRequest request) {

        return service.voidPayment(
                schoolId,
                paymentId,
                userId(jwt),
                isPlatformAdmin(jwt),
                request.reason());
    }

    private Long userId(Jwt jwt) {
        return jwt.getClaim("userId");
    }

    private boolean isPlatformAdmin(Jwt jwt) {
        return "PLATFORM_ADMIN".equals(jwt.getClaimAsString("platformRole"));
    }

    public record VoidPaymentRequest(
            @NotBlank
            @Size(max = 1000)
            String reason) {
    }
}