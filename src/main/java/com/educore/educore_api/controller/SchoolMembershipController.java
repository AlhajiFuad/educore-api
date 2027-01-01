package com.educore.educore_api.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.educore.educore_api.dto.CreateMembershipRequest;
import com.educore.educore_api.dto.MembershipResponse;
import com.educore.educore_api.dto.UpdateMembershipRequest;
import com.educore.educore_api.service.SchoolMembershipService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}/memberships")
public class SchoolMembershipController {

        private final SchoolMembershipService membershipService;

        public SchoolMembershipController(
                        SchoolMembershipService membershipService) {
                this.membershipService = membershipService;
        }

        @GetMapping("/page")
        public ResponseEntity<Page<MembershipResponse>> getMembershipsPage(
                        @PathVariable Long schoolId,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size,
                        @AuthenticationPrincipal Jwt jwt) {

                return ResponseEntity.ok(
                                membershipService.getMembershipsPage(
                                                schoolId,
                                                getUserId(jwt),
                                                isPlatformAdmin(jwt),
                                                page,
                                                size));
        }

        @GetMapping
        public ResponseEntity<List<MembershipResponse>> getMemberships(
                        @PathVariable Long schoolId,
                        @AuthenticationPrincipal Jwt jwt) {

                return ResponseEntity.ok(
                                membershipService.getMemberships(
                                                schoolId,
                                                getUserId(jwt),
                                                isPlatformAdmin(jwt)));
        }

        @PostMapping
        public ResponseEntity<MembershipResponse> addMembership(
                        @PathVariable Long schoolId,
                        @Valid @RequestBody CreateMembershipRequest request,
                        @AuthenticationPrincipal Jwt jwt) {

                MembershipResponse response = membershipService.addMembership(
                                schoolId,
                                getUserId(jwt),
                                isPlatformAdmin(jwt),
                                request);

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(response);
        }

        @PostMapping("/{membershipId}/accept")
        public ResponseEntity<MembershipResponse> acceptInvitation(
                        @PathVariable Long schoolId,
                        @PathVariable Long membershipId,
                        @AuthenticationPrincipal Jwt jwt) {

                return ResponseEntity.ok(
                                membershipService.acceptInvitation(
                                                schoolId,
                                                membershipId,
                                                getUserId(jwt)));
        }

        @PostMapping("/{membershipId}/decline")
        public ResponseEntity<MembershipResponse> declineInvitation(
                        @PathVariable Long schoolId,
                        @PathVariable Long membershipId,
                        @AuthenticationPrincipal Jwt jwt) {

                return ResponseEntity.ok(
                                membershipService.declineInvitation(
                                                schoolId,
                                                membershipId,
                                                getUserId(jwt)));
        }

        @PutMapping("/{membershipId}")
        public ResponseEntity<MembershipResponse> updateMembership(
                        @PathVariable Long schoolId,
                        @PathVariable Long membershipId,
                        @Valid @RequestBody UpdateMembershipRequest request,
                        @AuthenticationPrincipal Jwt jwt) {

                return ResponseEntity.ok(
                                membershipService.updateMembership(
                                                schoolId,
                                                membershipId,
                                                getUserId(jwt),
                                                isPlatformAdmin(jwt),
                                                request));
        }

        @DeleteMapping("/{membershipId}")
        public ResponseEntity<Void> removeMembership(
                        @PathVariable Long schoolId,
                        @PathVariable Long membershipId,
                        @AuthenticationPrincipal Jwt jwt) {

                membershipService.removeMembership(
                                schoolId,
                                membershipId,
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