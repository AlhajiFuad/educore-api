package com.educore.educore_api.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.enums.CalendarEventType;
import com.educore.educore_api.service.SchoolCommunicationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/schools/{schoolId}")
public class SchoolCommunicationController {

    private final SchoolCommunicationService service;

    public SchoolCommunicationController(
            SchoolCommunicationService service) {
        this.service = service;
    }

    @PostMapping("/calendar/events")
    public ResponseEntity<CalendarEventResponse> createEvent(
            @PathVariable Long schoolId,
            @Valid @RequestBody CreateCalendarEventRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                service.createEvent(schoolId, userId(jwt),
                        isPlatformAdmin(jwt), request));
    }

    @GetMapping("/calendar/events")
    public ResponseEntity<List<CalendarEventResponse>> getEvents(
            @PathVariable Long schoolId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,
            @RequestParam(required = false) CalendarEventType eventType,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getEvents(
                schoolId, userId(jwt), isPlatformAdmin(jwt),
                from, to, eventType));
    }

    @GetMapping("/calendar/events/page")
    public ResponseEntity<org.springframework.data.domain.Page<CalendarEventResponse>> getEventsPage(
            @PathVariable Long schoolId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to,
            @RequestParam(required = false) CalendarEventType eventType,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getEventsPage(
            schoolId, userId(jwt), isPlatformAdmin(jwt),
            from, to, eventType, pageable));
    }

    @PutMapping("/calendar/events/{eventId}")
    public ResponseEntity<CalendarEventResponse> updateEvent(
            @PathVariable Long schoolId,
            @PathVariable Long eventId,
            @Valid @RequestBody UpdateCalendarEventRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.updateEvent(
                schoolId, eventId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @PatchMapping("/calendar/events/{eventId}/publish")
    public ResponseEntity<CalendarEventResponse> publishEvent(
            @PathVariable Long schoolId,
            @PathVariable Long eventId,
            @RequestParam boolean published,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.publishEvent(
                schoolId, eventId, userId(jwt),
                isPlatformAdmin(jwt), published));
    }

    @DeleteMapping("/calendar/events/{eventId}")
    public ResponseEntity<Void> deleteEvent(
            @PathVariable Long schoolId,
            @PathVariable Long eventId,
            @AuthenticationPrincipal Jwt jwt) {

        service.deleteEvent(
                schoolId, eventId, userId(jwt), isPlatformAdmin(jwt));

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/announcements")
    public ResponseEntity<AnnouncementResponse> createAnnouncement(
            @PathVariable Long schoolId,
            @Valid @RequestBody CreateAnnouncementRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                service.createAnnouncement(schoolId, userId(jwt),
                        isPlatformAdmin(jwt), request));
    }

    @GetMapping("/announcements")
    public ResponseEntity<List<AnnouncementResponse>> getAnnouncements(
            @PathVariable Long schoolId,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getAnnouncements(
                schoolId, userId(jwt), isPlatformAdmin(jwt)));
    }

    @GetMapping("/announcements/page")
    public ResponseEntity<org.springframework.data.domain.Page<AnnouncementResponse>> getAnnouncementsPage(
            @PathVariable Long schoolId,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.getAnnouncementsPage(
            schoolId, userId(jwt), isPlatformAdmin(jwt), pageable));
    }

    @PutMapping("/announcements/{announcementId}")
    public ResponseEntity<AnnouncementResponse> updateAnnouncement(
            @PathVariable Long schoolId,
            @PathVariable Long announcementId,
            @Valid @RequestBody UpdateAnnouncementRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.updateAnnouncement(
                schoolId, announcementId, userId(jwt),
                isPlatformAdmin(jwt), request));
    }

    @PatchMapping("/announcements/{announcementId}/publish")
    public ResponseEntity<AnnouncementResponse> publishAnnouncement(
            @PathVariable Long schoolId,
            @PathVariable Long announcementId,
            @RequestParam boolean published,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(service.publishAnnouncement(
                schoolId, announcementId, userId(jwt),
                isPlatformAdmin(jwt), published));
    }

    @DeleteMapping("/announcements/{announcementId}")
    public ResponseEntity<Void> deleteAnnouncement(
            @PathVariable Long schoolId,
            @PathVariable Long announcementId,
            @AuthenticationPrincipal Jwt jwt) {

        service.deleteAnnouncement(
                schoolId, announcementId, userId(jwt), isPlatformAdmin(jwt));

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