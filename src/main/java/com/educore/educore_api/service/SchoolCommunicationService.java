package com.educore.educore_api.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class SchoolCommunicationService {

    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolCalendarEventRepository eventRepository;
    private final SchoolAnnouncementRepository announcementRepository;
    private final NotificationService notificationService;

    public SchoolCommunicationService(
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolCalendarEventRepository eventRepository,
            SchoolAnnouncementRepository announcementRepository,
            NotificationService notificationService) {
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.eventRepository = eventRepository;
        this.announcementRepository = announcementRepository;
        this.notificationService = notificationService;
    }

    // CALENDAR EVENTS

    @Transactional
    public CalendarEventResponse createEvent(
            Long schoolId, Long userId, boolean platformAdmin,
            CreateCalendarEventRequest request) {

        authorizeAdmin(schoolId, userId, platformAdmin);
        validateEventDates(request.startAt(), request.endAt());

        SchoolCalendarEvent event = new SchoolCalendarEvent(
                getSchool(schoolId),
                request.title().trim(),
                clean(request.description()),
                request.eventType(),
                request.startAt(),
                request.endAt(),
                request.allDay(),
                clean(request.location()),
                userId);

        return new CalendarEventResponse(eventRepository.save(event));
    }

    @Transactional(readOnly = true)
    public List<CalendarEventResponse> getEvents(
            Long schoolId, Long userId, boolean platformAdmin,
            LocalDateTime from, LocalDateTime to,
            CalendarEventType eventType) {

        authorizeMember(schoolId, userId, platformAdmin);
        validateEventDates(from, to);

        List<SchoolCalendarEvent> events;

        if (platformAdmin || isAdmin(schoolId, userId)) {
            if (eventType == null) {
                events = eventRepository
                        .findAllBySchool_IdAndStartAtLessThanEqualAndEndAtGreaterThanEqualOrderByStartAtAsc(
                                schoolId, to, from);
            } else {
                events = eventRepository
                        .findAllBySchool_IdAndEventTypeAndStartAtLessThanEqualAndEndAtGreaterThanEqualOrderByStartAtAsc(
                                schoolId, eventType, to, from);
            }
        } else {
            events = eventRepository
                    .findAllBySchool_IdAndPublishedTrueAndStartAtLessThanEqualAndEndAtGreaterThanEqualOrderByStartAtAsc(
                            schoolId, to, from);

            if (eventType != null) {
                events = events.stream()
                        .filter(event -> event.getEventType() == eventType)
                        .toList();
            }
        }

        return events.stream().map(CalendarEventResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<CalendarEventResponse> getEventsPage(
            Long schoolId, Long userId, boolean platformAdmin,
            LocalDateTime from, LocalDateTime to,
            CalendarEventType eventType, Pageable pageable) {

        authorizeMember(schoolId, userId, platformAdmin);
        validateEventDates(from, to);

        Pageable safePage = PageRequest.of(
            Math.max(0, pageable.getPageNumber()),
            Math.min(Math.max(1, pageable.getPageSize()), 100),
            Sort.by(Sort.Order.asc("startAt"), Sort.Order.asc("id")));

        boolean admin = platformAdmin || isAdmin(schoolId, userId);
        Page<SchoolCalendarEvent> result;

        if (admin) {
            result = eventType == null
                ? eventRepository.findAllBySchool_IdAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                    schoolId, to, from, safePage)
                : eventRepository.findAllBySchool_IdAndEventTypeAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                    schoolId, eventType, to, from, safePage);
        } else {
            result = eventType == null
                ? eventRepository.findAllBySchool_IdAndPublishedTrueAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                    schoolId, to, from, safePage)
                : eventRepository.findAllBySchool_IdAndPublishedTrueAndEventTypeAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                    schoolId, eventType, to, from, safePage);
        }

        return result.map(CalendarEventResponse::new);
    }

    @Transactional
    public CalendarEventResponse updateEvent(
            Long schoolId, Long eventId, Long userId,
            boolean platformAdmin, UpdateCalendarEventRequest request) {

        authorizeAdmin(schoolId, userId, platformAdmin);
        validateEventDates(request.startAt(), request.endAt());

        SchoolCalendarEvent event = getEvent(schoolId, eventId);
        event.update(
                request.title().trim(),
                clean(request.description()),
                request.eventType(),
                request.startAt(),
                request.endAt(),
                request.allDay(),
                clean(request.location()));

        return new CalendarEventResponse(eventRepository.save(event));
    }

    @Transactional
    public CalendarEventResponse publishEvent(
            Long schoolId, Long eventId, Long userId,
            boolean platformAdmin, boolean published) {

        authorizeAdmin(schoolId, userId, platformAdmin);

        SchoolCalendarEvent event = getEvent(schoolId, eventId);
        event.setPublished(published);

        return new CalendarEventResponse(eventRepository.save(event));
    }

    @Transactional
    public void deleteEvent(
            Long schoolId, Long eventId, Long userId,
            boolean platformAdmin) {

        authorizeAdmin(schoolId, userId, platformAdmin);
        eventRepository.delete(getEvent(schoolId, eventId));
    }

    // ANNOUNCEMENTS

    @Transactional
    public AnnouncementResponse createAnnouncement(
            Long schoolId, Long userId, boolean platformAdmin,
            CreateAnnouncementRequest request) {

        authorizeAdmin(schoolId, userId, platformAdmin);
        validateAnnouncementDates(
                request.publishAt(), request.expiresAt());

        SchoolAnnouncement announcement = new SchoolAnnouncement(
                getSchool(schoolId),
                request.title().trim(),
                request.content().trim(),
                request.publishAt(),
                request.expiresAt(),
                userId);

        return new AnnouncementResponse(
                announcementRepository.save(announcement));
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAnnouncements(
            Long schoolId, Long userId, boolean platformAdmin) {

        authorizeMember(schoolId, userId, platformAdmin);

        List<SchoolAnnouncement> announcements;

        if (platformAdmin || isAdmin(schoolId, userId)) {
            announcements = announcementRepository
                    .findAllBySchool_IdOrderByCreatedAtDesc(schoolId);
        } else {
            LocalDateTime now = LocalDateTime.now();

            List<SchoolAnnouncement> withoutExpiry =
                    announcementRepository
                    .findAllBySchool_IdAndPublishedTrueAndPublishAtLessThanEqualAndExpiresAtIsNullOrderByCreatedAtDesc(
                            schoolId, now);

            List<SchoolAnnouncement> withExpiry =
                    announcementRepository
                    .findAllBySchool_IdAndPublishedTrueAndPublishAtLessThanEqualAndExpiresAtGreaterThanEqualOrderByCreatedAtDesc(
                            schoolId, now, now);

            announcements = new ArrayList<>(withoutExpiry);
            announcements.addAll(withExpiry);
            announcements.sort((a, b) ->
                    b.getCreatedAt().compareTo(a.getCreatedAt()));
        }

        return announcements.stream()
                .map(AnnouncementResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<AnnouncementResponse> getAnnouncementsPage(
            Long schoolId, Long userId, boolean platformAdmin,
            Pageable pageable) {

        authorizeMember(schoolId, userId, platformAdmin);

        Pageable safePage = PageRequest.of(
            Math.max(0, pageable.getPageNumber()),
            Math.min(Math.max(1, pageable.getPageSize()), 100),
            Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));

        Page<SchoolAnnouncement> result;

        if (platformAdmin || isAdmin(schoolId, userId)) {
            result = announcementRepository.findAllBySchool_Id(
                schoolId, safePage);
        } else {
            result = announcementRepository.findVisibleAnnouncements(
                schoolId, LocalDateTime.now(), safePage);
        }

        return result.map(AnnouncementResponse::new);
    }

    @Transactional
    public AnnouncementResponse updateAnnouncement(
            Long schoolId, Long announcementId, Long userId,
            boolean platformAdmin, UpdateAnnouncementRequest request) {

        authorizeAdmin(schoolId, userId, platformAdmin);
        validateAnnouncementDates(
                request.publishAt(), request.expiresAt());

        SchoolAnnouncement announcement =
                getAnnouncement(schoolId, announcementId);

        announcement.update(
                request.title().trim(),
                request.content().trim(),
                request.publishAt(),
                request.expiresAt());

        return new AnnouncementResponse(
                announcementRepository.save(announcement));
    }

    @Transactional
    public AnnouncementResponse publishAnnouncement(
            Long schoolId, Long announcementId, Long userId,
            boolean platformAdmin, boolean published) {

        authorizeAdmin(schoolId, userId, platformAdmin);

        SchoolAnnouncement announcement =
                getAnnouncement(schoolId, announcementId);

        announcement.setPublished(published);

        SchoolAnnouncement saved = announcementRepository.save(announcement);

        if (published
                && (saved.getPublishAt() == null
                    || !saved.getPublishAt().isAfter(LocalDateTime.now()))) {
            notificationService.notifySchoolStudentsAndParents(
                schoolId,
                NotificationType.ANNOUNCEMENT,
                "New school announcement",
                saved.getTitle());
        }

        return new AnnouncementResponse(saved);
    }

    @Transactional
    public void deleteAnnouncement(
            Long schoolId, Long announcementId, Long userId,
            boolean platformAdmin) {

        authorizeAdmin(schoolId, userId, platformAdmin);

        announcementRepository.delete(
                getAnnouncement(schoolId, announcementId));
    }

    // AUTHORIZATION AND VALIDATION

    private void authorizeMember(
            Long schoolId, Long userId, boolean platformAdmin) {

        School school = getSchool(schoolId);

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "School is not active.");
        }

        if (platformAdmin) {
            return;
        }

        SchoolMembership membership = membershipRepository
                .findByUser_IdAndSchool_Id(userId, schoolId)
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Active school membership is required."));
    }

    private void authorizeAdmin(
            Long schoolId, Long userId, boolean platformAdmin) {

        authorizeMember(schoolId, userId, platformAdmin);

        if (!platformAdmin && !isAdmin(schoolId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only school administrators can manage school communication.");
        }
    }

    private boolean isAdmin(Long schoolId, Long userId) {
        return membershipRepository
                .findByUser_IdAndSchool_Id(userId, schoolId)
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .map(m -> m.getRole() == SchoolRole.SCHOOL_ADMIN)
                .orElse(false);
    }

    private School getSchool(Long schoolId) {
        return schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "School not found."));
    }

    private SchoolCalendarEvent getEvent(Long schoolId, Long eventId) {
        return eventRepository.findByIdAndSchool_IdForUpdate(eventId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Calendar event not found."));
    }

    private SchoolAnnouncement getAnnouncement(
            Long schoolId, Long announcementId) {
        return announcementRepository
                .findByIdAndSchool_IdForUpdate(announcementId, schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Announcement not found."));
    }

    private void validateEventDates(
            LocalDateTime startAt, LocalDateTime endAt) {
        if (startAt == null || endAt == null || endAt.isBefore(startAt)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Event end date/time must not be before its start.");
        }
    }

    private void validateAnnouncementDates(
            LocalDateTime publishAt, LocalDateTime expiresAt) {
        if (publishAt != null && expiresAt != null
                && !expiresAt.isAfter(publishAt)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Announcement expiry must be after its publication date.");
        }
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}