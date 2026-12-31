
package com.educore.educore_api.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.educore.educore_api.service.NotificationService;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchoolCommunicationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private NotificationService notificationService;

    private Long schoolId;
    private Long adminId;

    private final List<String> schoolEmails = new ArrayList<>();
    private final List<String> userEmails = new ArrayList<>();

    @BeforeEach
    void setUp() {
        String schoolEmail = uniqueEmail("school");
        String adminEmail = uniqueEmail("admin");

        schoolEmails.add(schoolEmail);
        userEmails.add(adminEmail);

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address,
                    region, town, onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Communication Test Academy",
                schoolEmail,
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser("Test Administrator", adminEmail);
        createMembership(adminId, schoolId, "SCHOOL_ADMIN", "ACTIVE");
    }

    @AfterEach
    void cleanUp() {
        for (String email : schoolEmails) {
            jdbcTemplate.update("""
                    DELETE FROM school_memberships
                    WHERE school_id = (
                        SELECT id FROM schools WHERE email = ?
                    )
                    """, email);

            jdbcTemplate.update(
                    "DELETE FROM schools WHERE email = ?",
                    email);
        }

        for (String email : userEmails) {
            jdbcTemplate.update("""
                    DELETE FROM refresh_tokens
                    WHERE user_id = (
                        SELECT id FROM users WHERE email = ?
                    )
                    """, email);

            jdbcTemplate.update(
                    "DELETE FROM users WHERE email = ?",
                    email);
        }
    }

    @Test
    void administratorCanCreatePublishAndListCalendarEvent()
            throws Exception {

        String response = mockMvc.perform(post(eventsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validEventJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Science Exhibition"))
                .andExpect(jsonPath("$.published").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long eventId = new tools.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();

        mockMvc.perform(patch(eventsUrl() + "/" + eventId + "/publish")
                .with(userJwt(adminId))
                .param("published", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));

        mockMvc.perform(get(eventsUrl())
                .with(userJwt(adminId))
                .param("from", "2027-01-01T00:00:00")
                .param("to", "2027-12-31T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Science Exhibition"));
    }

    @Test
    void calendarEventDatesMustBeValid() throws Exception {
        mockMvc.perform(post(eventsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "Invalid Event",
                            "description": "Invalid date range",
                            "eventType": "EXAMINATION",
                            "startAt": "2027-05-20T10:00:00",
                            "endAt": "2027-05-19T10:00:00",
                            "allDay": false,
                            "location": "Main Hall"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void activeTeacherCanReadPublishedEventsButNotDrafts()
            throws Exception {

        Long teacherId = createUser(
                "Test Teacher", uniqueEmail("teacher"));

        createMembership(teacherId, schoolId, "TEACHER", "ACTIVE");

        mockMvc.perform(post(eventsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validEventJson()))
                .andExpect(status().isCreated());

        String publishedResponse = mockMvc.perform(post(eventsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validEventJson().replace(
                        "Science Exhibition", "Published Sports Day")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long publishedId = new tools.jackson.databind.ObjectMapper()
                .readTree(publishedResponse)
                .get("id")
                .asLong();

        mockMvc.perform(patch(eventsUrl() + "/" + publishedId + "/publish")
                .with(userJwt(adminId))
                .param("published", "true"))
                .andExpect(status().isOk());

        mockMvc.perform(get(eventsUrl())
                .with(userJwt(teacherId))
                .param("from", "2027-01-01T00:00:00")
                .param("to", "2027-12-31T23:59:59"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Published Sports Day"));
    }

    @Test
    void teacherCannotCreateCalendarEvents() throws Exception {
        Long teacherId = createUser(
                "Non Admin Teacher", uniqueEmail("teacher"));

        createMembership(teacherId, schoolId, "TEACHER", "ACTIVE");

        mockMvc.perform(post(eventsUrl())
                .with(userJwt(teacherId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validEventJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    void administratorCanCreatePublishAndListAnnouncement()
            throws Exception {

        String response = mockMvc.perform(post(announcementsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "First Term Begins",
                            "content": "School reopens for the first term.",
                            "publishAt": "2026-01-01T08:00:00",
                            "expiresAt": "2027-12-31T23:59:59"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("First Term Begins"))
                .andExpect(jsonPath("$.published").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long announcementId = new tools.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();

        mockMvc.perform(patch(
                announcementsUrl() + "/" + announcementId + "/publish")
                .with(userJwt(adminId))
                .param("published", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));

        mockMvc.perform(get(announcementsUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("First Term Begins"));
    }

    @Test
    void activeTeacherCanReadPublishedAnnouncements()
            throws Exception {

        Long teacherId = createUser(
                "Announcement Reader", uniqueEmail("teacher"));

        createMembership(teacherId, schoolId, "TEACHER", "ACTIVE");

        String response = mockMvc.perform(post(announcementsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "Parent Meeting",
                            "content": "A parent meeting will be held.",
                            "publishAt": "2026-01-01T08:00:00",
                            "expiresAt": "2027-12-31T23:59:59"
                        }
                        """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long announcementId = new tools.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();

        mockMvc.perform(patch(
                announcementsUrl() + "/" + announcementId + "/publish")
                .with(userJwt(adminId))
                .param("published", "true"))
                .andExpect(status().isOk());

        mockMvc.perform(get(announcementsUrl())
                .with(userJwt(teacherId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Parent Meeting"));
    }

    @Test
    void scheduledAndExpiredAnnouncementsAreHiddenFromMembers()
            throws Exception {

        Long teacherId = createUser(
                "Announcement Member", uniqueEmail("teacher"));

        createMembership(teacherId, schoolId, "TEACHER", "ACTIVE");

        createAndPublishAnnouncement(
                "Future Announcement",
                "This should not be visible yet.",
                "2028-01-01T08:00:00",
                "2028-12-31T23:59:59");

        createAndPublishAnnouncement(
                "Expired Announcement",
                "This announcement has expired.",
                "2025-01-01T08:00:00",
                "2025-12-31T23:59:59");

        mockMvc.perform(get(announcementsUrl())
                .with(userJwt(teacherId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void scheduledAnnouncementNotifiesStudentOnceWhenPublicationTimeArrives()
            throws Exception {
        Long studentId = createStudentRecipient();

        createAndPublishAnnouncement(
                "Scheduled Notification Test",
                "The scheduled announcement content.",
                "2028-01-01T08:00:00",
                "2029-12-31T23:59:59");

        Long announcementId = jdbcTemplate.queryForObject("""
                SELECT id FROM school_announcements
                WHERE school_id = ? AND title = ?
                """, Long.class, schoolId, "Scheduled Notification Test");

        org.junit.jupiter.api.Assertions.assertEquals(
                0, countAnnouncementNotifications(announcementId));

        jdbcTemplate.update("""
                UPDATE school_announcements
                SET publish_at = CURRENT_TIMESTAMP - INTERVAL '1 hour'
                WHERE id = ?
                """, announcementId);

        notificationService.dispatchDueAnnouncementNotifications();

        org.junit.jupiter.api.Assertions.assertEquals(
                1, countAnnouncementNotifications(announcementId));

        Integer recipientCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM school_notifications
                WHERE school_id = ?
                  AND recipient_membership_id = (
                      SELECT membership_id FROM student_profiles WHERE id = ?
                  )
                  AND type = 'ANNOUNCEMENT'
                  AND related_entity_id = ?
                """, Integer.class, schoolId, studentId, announcementId);

        org.junit.jupiter.api.Assertions.assertEquals(1, recipientCount);

        notificationService.dispatchDueAnnouncementNotifications();

        org.junit.jupiter.api.Assertions.assertEquals(
                1, countAnnouncementNotifications(announcementId));
    }

    @Test
    void expiredAnnouncementDoesNotGenerateNotifications()
            throws Exception {
        createStudentRecipient();

        createAndPublishAnnouncement(
                "Expired Notification Test",
                "This expired announcement must not notify anyone.",
                "2025-01-01T08:00:00",
                "2025-12-31T23:59:59");

        Long announcementId = jdbcTemplate.queryForObject("""
                SELECT id FROM school_announcements
                WHERE school_id = ? AND title = ?
                """, Long.class, schoolId, "Expired Notification Test");

        notificationService.dispatchDueAnnouncementNotifications();

        org.junit.jupiter.api.Assertions.assertEquals(
                0, countAnnouncementNotifications(announcementId));
    }

    @Test
    void announcementExpiryMustBeAfterPublicationDate()
            throws Exception {

        mockMvc.perform(post(announcementsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "Invalid Announcement",
                            "content": "Invalid date range.",
                            "publishAt": "2027-05-20T10:00:00",
                            "expiresAt": "2027-05-19T10:00:00"
                        }
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void administratorCannotAccessAnotherSchoolsCommunicationRecords()
            throws Exception {

        String otherSchoolEmail = uniqueEmail("other-school");
        String otherAdminEmail = uniqueEmail("other-admin");

        schoolEmails.add(otherSchoolEmail);
        userEmails.add(otherAdminEmail);

        Long otherSchoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address,
                    region, town, onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Other Academy",
                otherSchoolEmail,
                "0551234567",
                "Other Address",
                "Greater Accra",
                "Accra");

        Long otherAdminId = createUser(
                "Other Administrator", otherAdminEmail);

        createMembership(
                otherAdminId, otherSchoolId, "SCHOOL_ADMIN", "ACTIVE");

        mockMvc.perform(get("/api/schools/" + otherSchoolId + "/calendar/events")
                .with(userJwt(adminId))
                .param("from", "2027-01-01T00:00:00")
                .param("to", "2027-12-31T23:59:59"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/schools/" + schoolId + "/calendar/events")
                .with(userJwt(otherAdminId))
                .param("from", "2027-01-01T00:00:00")
                .param("to", "2027-12-31T23:59:59"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUsersCannotAccessSchoolCommunicationEndpoints()
            throws Exception {

        mockMvc.perform(get(eventsUrl())
                .param("from", "2027-01-01T00:00:00")
                .param("to", "2027-12-31T23:59:59"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(announcementsUrl()))
                .andExpect(status().isUnauthorized());
    }


    @Test
    void paginatedCalendarEventsReturnMetadataAndPublishedVisibility()
            throws Exception {
        Long teacherId = createUser(
                "Calendar Reader", uniqueEmail("teacher"));
        createMembership(teacherId, schoolId, "TEACHER", "ACTIVE");

        for (int i = 1; i <= 3; i++) {
            String body = validEventJson().replace(
                    "Science Exhibition", "Science Event " + i);

            String response = mockMvc.perform(post(eventsUrl())
                    .with(userJwt(adminId))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            if (i < 3) {
                Long eventId = new tools.jackson.databind.ObjectMapper()
                        .readTree(response).get("id").asLong();

                mockMvc.perform(patch(
                        eventsUrl() + "/" + eventId + "/publish")
                        .with(userJwt(adminId))
                        .param("published", "true"))
                        .andExpect(status().isOk());
            }
        }

        mockMvc.perform(get(eventsUrl() + "/page")
                .with(userJwt(adminId))
                .param("from", "2027-01-01T00:00:00")
                .param("to", "2027-12-31T23:59:59")
                .param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(3));

        mockMvc.perform(get(eventsUrl() + "/page")
                .with(userJwt(teacherId))
                .param("from", "2027-01-01T00:00:00")
                .param("to", "2027-12-31T23:59:59")
                .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void paginatedAnnouncementsFilterScheduledAndExpiredItems()
            throws Exception {
        Long teacherId = createUser(
                "Announcement Reader", uniqueEmail("teacher"));
        createMembership(teacherId, schoolId, "TEACHER", "ACTIVE");

        createAndPublishAnnouncement("Visible Announcement A", "Visible content.",
                "2026-01-01T08:00:00", "2027-12-31T23:59:59");
        createAndPublishAnnouncement("Visible Announcement B", "Visible content.",
                "2026-01-01T08:00:00", "2027-12-31T23:59:59");
        createAndPublishAnnouncement("Future Announcement", "Future content.",
                "2028-01-01T08:00:00", "2028-12-31T23:59:59");
        createAndPublishAnnouncement("Expired Announcement", "Expired content.",
                "2025-01-01T08:00:00", "2025-12-31T23:59:59");

        mockMvc.perform(get(announcementsUrl() + "/page")
                .with(userJwt(adminId))
                .param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get(announcementsUrl() + "/page")
                .with(userJwt(teacherId))
                .param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].title")
                        .value("Visible Announcement B"));
    }

    private Long createStudentRecipient() {
        String email = uniqueEmail("scheduled-student");
        Long studentUserId = createUser("Scheduled Student", email);
        Long membershipId = createMembership(
                studentUserId, schoolId, "STUDENT", "ACTIVE");

        return jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles (
                    membership_id, school_id, admission_number
                )
                VALUES (?, ?, ?)
                RETURNING id
                """, Long.class, membershipId, schoolId,
                "ADM-" + UUID.randomUUID());
    }

    private Integer countAnnouncementNotifications(Long announcementId) {
        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM school_notifications
                WHERE school_id = ?
                  AND type = 'ANNOUNCEMENT'
                  AND related_entity_id = ?
                """, Integer.class, schoolId, announcementId);
    }

    private void createAndPublishAnnouncement(
            String title,
            String content,
            String publishAt,
            String expiresAt) throws Exception {

        String response = mockMvc.perform(post(announcementsUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "%s",
                            "content": "%s",
                            "publishAt": "%s",
                            "expiresAt": "%s"
                        }
                        """.formatted(title, content, publishAt, expiresAt)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long id = new tools.jackson.databind.ObjectMapper()
                .readTree(response)
                .get("id")
                .asLong();

        mockMvc.perform(patch(
                announcementsUrl() + "/" + id + "/publish")
                .with(userJwt(adminId))
                .param("published", "true"))
                .andExpect(status().isOk());
    }

    private String validEventJson() {
        return """
                {
                    "title": "Science Exhibition",
                    "description": "Annual school science exhibition.",
                    "eventType": "EXAMINATION",
                    "startAt": "2027-03-15T09:00:00",
                    "endAt": "2027-03-15T15:00:00",
                    "allDay": false,
                    "location": "Main Hall"
                }
                """;
    }

    private Long createUser(String fullName, String email) {
        userEmails.add(email);

        return jdbcTemplate.queryForObject("""
                INSERT INTO users (
                    full_name, email, password_hash, enabled
                )
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                fullName,
                email,
                "test-password-hash");
    }

    private Long createMembership(
            Long userId,
            Long targetSchoolId,
            String role,
            String status) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (
                    user_id, school_id, role, status
                )
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId,
                targetSchoolId,
                role,
                status);
    }

    private String eventsUrl() {
        return "/api/schools/" + schoolId + "/calendar/events";
    }

    private String announcementsUrl() {
        return "/api/schools/" + schoolId + "/announcements";
    }

    private RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId));
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }
}
