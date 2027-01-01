package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.educore.educore_api.dto.InvitationResponse;
import com.educore.educore_api.service.SchoolMembershipService;

@RestController
@RequestMapping("/api/me")
public class MeController {

    private final SchoolMembershipService membershipService;

    public MeController(SchoolMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping("/invitations/page")
    public ResponseEntity<org.springframework.data.domain.Page<InvitationResponse>>
            getMyInvitationsPage(
                    @AuthenticationPrincipal Jwt jwt,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "0") int page,
                    @org.springframework.web.bind.annotation.RequestParam(
                            defaultValue = "20") int size) {

        Object userId = jwt.getClaim("userId");

        if (!(userId instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user ID is missing.");
        }

        return ResponseEntity.ok(
                membershipService.getMyInvitationsPage(
                        ((Number) userId).longValue(), page, size));
    }

    @GetMapping("/invitations")
    public ResponseEntity<List<InvitationResponse>> getMyInvitations(
            @AuthenticationPrincipal Jwt jwt) {

        Object userId = jwt.getClaim("userId");

        if (!(userId instanceof Number)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated user ID is missing.");
        }

        return ResponseEntity.ok(
                membershipService.getMyInvitations(
                        ((Number) userId).longValue()));
    }
}