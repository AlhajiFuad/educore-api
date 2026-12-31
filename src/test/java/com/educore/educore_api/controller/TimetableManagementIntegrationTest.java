

package com.educore.educore_api.controller;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TimetableManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long schoolId;
    private Long adminId;
    private Long teacherId;
    private Long teacherProfileId;
    private Long academicYearId;
    private Long classId;
    private Long secondClassId;
    private Long classSubjectId;
    private Long secondClassSubjectId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address,
                    region, town, onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Timetable Test Academy",
                "school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser(
                "Test Administrator",
                "admin-" + suffix + "@example.com");

        createMembership(adminId, "SCHOOL_ADMIN", "ACTIVE");

        teacherId = createUser(
                "Test Teacher",
                "teacher-" + suffix + "@example.com");

        Long teacherMembershipId =
                createMembership(teacherId, "TEACHER", "ACTIVE");

        teacherProfileId = jdbcTemplate.queryForObject("""
                INSERT INTO teacher_profiles (
                    membership_id, employee_number, qualification
                )
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                teacherMembershipId,
                "TCH-" + suffix.substring(0, 8),
                "B.Ed");

        academicYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years (
                    school_id, name, start_date, end_date
                )
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "2026/2027",
                java.sql.Date.valueOf("2026-09-01"),
                java.sql.Date.valueOf("2027-07-31"));

        classId = createClass("Primary 1", "A");
        secondClassId = createClass("Primary 2", "A");

        classSubjectId = createClassSubject(
                classId, "MATH", "Mathematics");

        secondClassSubjectId = createClassSubject(
                secondClassId, "ENG", "English");
    }

    @Test
    void administratorCanCreateListUpdateAndDeleteTimetableEntry()
            throws Exception {

        String response = mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId,
                        teacherProfileId,
                        "MONDAY",
                        "08:00:00",
                        "09:00:00",
                        "Room 1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.className").value("Primary 1"))
                .andExpect(jsonPath("$.subjectName").value("Mathematics"))
                .andExpect(jsonPath("$.teacherName").value("Test Teacher"))
                .andExpect(jsonPath("$.dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$.room").value("Room 1"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long entryId = new tools.jackson.databind.ObjectMapper()
                .readTree(response).get("id").asLong();

        mockMvc.perform(get(timetableUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(entryId));

        mockMvc.perform(put(timetableUrl() + "/" + entryId)
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId,
                        teacherProfileId,
                        "TUESDAY",
                        "09:00:00",
                        "10:00:00",
                        "Room 2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dayOfWeek").value("TUESDAY"))
                .andExpect(jsonPath("$.room").value("Room 2"));

        mockMvc.perform(delete(timetableUrl() + "/" + entryId)
                .with(userJwt(adminId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(timetableUrl())
                .with(userJwt(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void administratorCanRetrievePaginatedTimetableEntries()
            throws Exception {

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, teacherProfileId,
                        "TUESDAY", "09:00:00", "10:00:00", "Room 2")))
                .andExpect(status().isCreated());

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, teacherProfileId,
                        "MONDAY", "08:00:00", "09:00:00", "Room 1")))
                .andExpect(status().isCreated());

        mockMvc.perform(get(timetableUrl() + "/page")
                .with(userJwt(adminId))
                .param("page", "0")
                .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].dayOfWeek").value("MONDAY"));

        mockMvc.perform(get(timetableUrl() + "/page")
                .with(userJwt(adminId))
                .param("page", "-1"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(timetableUrl() + "/page")
                .with(userJwt(adminId))
                .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void overlappingEntriesForSameClassAreRejected()
            throws Exception {

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, null,
                        "MONDAY", "08:00:00", "09:00:00", null)))
                .andExpect(status().isCreated());

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, null,
                        "MONDAY", "08:30:00", "09:30:00", null)))
                .andExpect(status().isConflict());
    }

    @Test
    void overlappingEntriesForSameTeacherAreRejected()
            throws Exception {

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, teacherProfileId,
                        "MONDAY", "08:00:00", "09:00:00", null)))
                .andExpect(status().isCreated());

        mockMvc.perform(post(timetableUrl(secondClassId))
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        secondClassSubjectId, teacherProfileId,
                        "MONDAY", "08:30:00", "09:30:00", null)))
                .andExpect(status().isConflict());
    }

    @Test
    void overlappingEntriesForSameRoomAreRejected()
            throws Exception {

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, null,
                        "MONDAY", "08:00:00", "09:00:00", "Room A")))
                .andExpect(status().isCreated());

        mockMvc.perform(post(timetableUrl(secondClassId))
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        secondClassSubjectId, null,
                        "MONDAY", "08:30:00", "09:30:00", "Room A")))
                .andExpect(status().isConflict());
    }

    @Test
    void entriesWithTouchingTimeBoundariesAreAllowed()
            throws Exception {

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, null,
                        "MONDAY", "08:00:00", "09:00:00", null)))
                .andExpect(status().isCreated());

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, null,
                        "MONDAY", "09:00:00", "10:00:00", null)))
                .andExpect(status().isCreated());
    }

    @Test
    void endTimeMustBeAfterStartTime() throws Exception {
        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId, null,
                        "MONDAY", "10:00:00", "09:00:00", null)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void teacherCannotManageTimetable() throws Exception {
        mockMvc.perform(get(timetableUrl())
                .with(userJwt(teacherId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void classSubjectMustBelongToRequestedClass() throws Exception {
        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        secondClassSubjectId,
                        null,
                        "MONDAY",
                        "08:00:00",
                        "09:00:00",
                        null)))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherMustBelongToSameSchool() throws Exception {
        String suffix = UUID.randomUUID().toString();

        Long otherSchoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (name, email, onboarding_status)
                VALUES (?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Other Academy",
                "other-" + suffix + "@example.com");

        Long otherTeacherId = createUser(
                "Other School Teacher",
                "other-teacher-" + suffix + "@example.com");

        Long otherMembershipId = jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (
                    user_id, school_id, role, status
                )
                VALUES (?, ?, 'TEACHER', 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                otherTeacherId,
                otherSchoolId);

        Long otherTeacherProfileId = jdbcTemplate.queryForObject("""
                INSERT INTO teacher_profiles (membership_id)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                otherMembershipId);

        mockMvc.perform(post(timetableUrl())
                .with(userJwt(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(entryBody(
                        classSubjectId,
                        otherTeacherProfileId,
                        "MONDAY",
                        "08:00:00",
                        "09:00:00",
                        null)))
                .andExpect(status().isNotFound());
    }

    private Long createClass(String name, String stream) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_classes (
                    school_id, academic_year_id, name, level, stream
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                academicYearId,
                name,
                "Primary",
                stream);
    }

    private Long createClassSubject(
            Long targetClassId, String code, String name) {

        Long subjectId = jdbcTemplate.queryForObject("""
                INSERT INTO subjects (school_id, code, name)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                code,
                name);

        return jdbcTemplate.queryForObject("""
                INSERT INTO class_subjects (school_class_id, subject_id)
                VALUES (?, ?)
                RETURNING id
                """,
                Long.class,
                targetClassId,
                subjectId);
    }

    private Long createUser(String fullName, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, enabled)
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                fullName,
                email,
                "test-password-hash");
    }

    private Long createMembership(Long userId, String role, String status) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId,
                schoolId,
                role,
                status);
    }

    private String timetableUrl() {
        return timetableUrl(classId);
    }

    private String timetableUrl(Long targetClassId) {
        return "/api/schools/" + schoolId
                + "/classes/" + targetClassId + "/timetable";
    }

    private String entryBody(
            Long targetClassSubjectId,
            Long targetTeacherId,
            String day,
            String start,
            String end,
            String room) {

        return """
                {
                    "classSubjectId": %d,
                    "teacherId": %s,
                    "dayOfWeek": "%s",
                    "startTime": "%s",
                    "endTime": "%s",
                    "room": %s
                }
                """.formatted(
                targetClassSubjectId,
                targetTeacherId == null ? "null" : targetTeacherId.toString(),
                day,
                start,
                end,
                room == null ? "null" : "\"" + room + "\"");
    }

    private RequestPostProcessor userJwt(Long userId) {
        return jwt().jwt(token -> token.claim("userId", userId));
    }
}
