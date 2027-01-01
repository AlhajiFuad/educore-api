package com.educore.educore_api.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.educore.educore_api.enums.NotificationType;
import com.educore.educore_api.service.NotificationService;
import com.educore.educore_api.repository.StudentProfileRepository;
import com.educore.educore_api.entity.StudentProfile;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@org.springframework.transaction.annotation.Transactional
class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private StudentProfileRepository studentProfileRepository;

    private Long schoolId;
    private Long studentId;
    private Long studentUserId;
    private Long parentUserId;
    private Long unrelatedParentUserId;
    private Long adminUserId;
    private Long feeAssignmentId;

    private JwtRequestPostProcessor adminToken;
    private JwtRequestPostProcessor studentToken;
    private JwtRequestPostProcessor parentToken;
    private JwtRequestPostProcessor unrelatedParentToken;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        schoolId = jdbcTemplate.queryForObject("""
                INSERT INTO schools (
                    name, email, phone_number, address, region, town,
                    onboarding_status
                )
                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                "Notification School " + suffix,
                "notification-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminUserId = createUser(
                "Notification Admin " + suffix,
                "notification-admin-" + suffix + "@example.com");

        createMembership(adminUserId, "SCHOOL_ADMIN");

        adminToken = jwt().jwt(token ->
                token.claim("userId", adminUserId));

        studentUserId = createUser(
                "Notification Student " + suffix,
                "notification-student-" + suffix + "@example.com");

        Long studentMembershipId = createMembership(
                studentUserId, "STUDENT");

        studentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles (
                    membership_id, school_id, admission_number
                )
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                studentMembershipId,
                schoolId,
                "NOTIFY-" + suffix);

        parentUserId = createUser(
                "Linked Parent " + suffix,
                "notification-parent-" + suffix + "@example.com");

        Long parentMembershipId = createMembership(
                parentUserId, "PARENT");

        unrelatedParentUserId = createUser(
                "Unrelated Parent " + suffix,
                "notification-unrelated-" + suffix + "@example.com");

        createMembership(unrelatedParentUserId, "PARENT");

        jdbcTemplate.update("""
                INSERT INTO student_guardians (
                    school_id, student_id, parent_membership_id,
                    relationship, is_primary_contact,
                    is_emergency_contact, can_access_portal
                )
                VALUES (?, ?, ?, 'MOTHER', TRUE, TRUE, TRUE)
                """,
                schoolId,
                studentId,
                parentMembershipId);

        createOverdueFeeAssignment();

        studentToken = jwt().jwt(token ->
                token.claim("userId", studentUserId));

        parentToken = jwt().jwt(token ->
                token.claim("userId", parentUserId));

        unrelatedParentToken = jwt().jwt(token ->
                token.claim("userId", unrelatedParentUserId));
    }

    @Test
    void studentAndLinkedParentReceiveNotificationsButUnlinkedParentDoesNot()
            throws Exception {

        notificationService.notifySchoolStudentsAndParents(
                schoolId,
                NotificationType.ANNOUNCEMENT,
                "New school announcement",
                "The school will hold a meeting.");

        mockMvc.perform(get(baseUrl()).with(studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("ANNOUNCEMENT"))
                .andExpect(jsonPath("$[0].title")
                        .value("New school announcement"));

        mockMvc.perform(get(baseUrl()).with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(studentId));

        mockMvc.perform(get(baseUrl()).with(unrelatedParentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void recipientCanFilterUnreadNotificationsAndMarkOneAsRead()
            throws Exception {

        notificationService.notifyStudentAndGuardians(
                getStudent(),
                NotificationType.ATTENDANCE,
                "Attendance alert",
                "The student was marked absent.");

        mockMvc.perform(get(baseUrl())
                .param("unreadOnly", "true")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].read").value(false));

        mockMvc.perform(get(baseUrl() + "/unread-count")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(content().string("1"));

        Long notificationId = jdbcTemplate.queryForObject("""
                SELECT id
                FROM school_notifications
                WHERE school_id = ?
                  AND recipient_membership_id = (
                      SELECT id FROM school_memberships
                      WHERE user_id = ? AND school_id = ?
                  )
                """,
                Long.class,
                schoolId,
                parentUserId,
                schoolId);

        mockMvc.perform(patch(baseUrl() + "/" + notificationId + "/read")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.readAt").isNotEmpty());

        mockMvc.perform(get(baseUrl() + "/unread-count")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(content().string("0"));

        mockMvc.perform(get(baseUrl())
                .param("unreadOnly", "true")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void paginatedNotificationsSupportUnreadFilteringAndPageMetadata()
            throws Exception {
        notificationService.notifyStudentAndGuardians(
                getStudent(), NotificationType.ATTENDANCE,
                "First alert", "First notification.");
        notificationService.notifyStudentAndGuardians(
                getStudent(), NotificationType.FEE_PAYMENT,
                "Second alert", "Second notification.");

        mockMvc.perform(get(baseUrl() + "/page")
                .param("unreadOnly", "true")
                .param("page", "0")
                .param("size", "1")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content[0].read").value(false));

        Long notificationId = jdbcTemplate.queryForObject("""
                SELECT id
                FROM school_notifications
                WHERE school_id = ?
                  AND recipient_membership_id = (
                      SELECT id FROM school_memberships
                      WHERE user_id = ? AND school_id = ?
                  )
                ORDER BY created_at ASC
                LIMIT 1
                """, Long.class, schoolId, parentUserId, schoolId);

        mockMvc.perform(patch(baseUrl() + "/" + notificationId + "/read")
                .with(parentToken))
                .andExpect(status().isOk());

        mockMvc.perform(get(baseUrl() + "/page")
                .param("unreadOnly", "true")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get(baseUrl() + "/page")
                .param("unreadOnly", "false")
                .with(unrelatedParentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void parentCannotReadAnotherUsersNotification() throws Exception {
        notificationService.notifyStudentAndGuardians(
                getStudent(),
                NotificationType.ATTENDANCE,
                "Attendance alert",
                "The student was marked late.");

        Long notificationId = jdbcTemplate.queryForObject("""
                SELECT id
                FROM school_notifications
                WHERE school_id = ?
                  AND recipient_membership_id = (
                      SELECT id FROM school_memberships
                      WHERE user_id = ? AND school_id = ?
                  )
                """,
                Long.class,
                schoolId,
                parentUserId,
                schoolId);

        mockMvc.perform(patch(baseUrl() + "/" + notificationId + "/read")
                .with(unrelatedParentToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void markAllReadMarksEveryUnreadNotification() throws Exception {
        notificationService.notifyStudentAndGuardians(
                getStudent(),
                NotificationType.ATTENDANCE,
                "Attendance alert",
                "First attendance alert.");

        notificationService.notifyStudentAndGuardians(
                getStudent(),
                NotificationType.FEE_PAYMENT,
                "Payment received",
                "A payment was received.");

        mockMvc.perform(patch(baseUrl() + "/read-all")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));

        mockMvc.perform(get(baseUrl() + "/unread-count")
                .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(content().string("0"));
    }

    @Test
    void unauthenticatedUserCannotAccessNotifications() throws Exception {
        mockMvc.perform(get(baseUrl()))
                .andExpect(status().isUnauthorized());
    }


    @Test
    void adminCanSendOverdueFeeRemindersToStudentAndLinkedParent()
            throws Exception {

        mockMvc.perform(post(baseUrl() + "/fee-reminders")
                .param("asOf", LocalDate.now().toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));

        mockMvc.perform(get(baseUrl()).with(studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("FEE_REMINDER"))
                .andExpect(jsonPath("$[0].title")
                        .value("Overdue fee reminder"))
                .andExpect(jsonPath("$[0].message")
                        .value(org.hamcrest.Matchers.containsString("Tuition Fee")))
                .andExpect(jsonPath("$[0].message")
                        .value(org.hamcrest.Matchers.containsString("GHS 1500.00")));

        mockMvc.perform(get(baseUrl()).with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("FEE_REMINDER"));

        mockMvc.perform(get(baseUrl()).with(unrelatedParentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void sendingFeeRemindersAgainDoesNotCreateDuplicates()
            throws Exception {

        mockMvc.perform(post(baseUrl() + "/fee-reminders")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));

        mockMvc.perform(post(baseUrl() + "/fee-reminders")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string("0"));

        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM school_notifications
                WHERE school_id = ?
                  AND type = 'FEE_REMINDER'
                """, Integer.class, schoolId);

        org.junit.jupiter.api.Assertions.assertEquals(2, count);
    }

    @Test
    void waivedFeeDoesNotGenerateReminder() throws Exception {
        jdbcTemplate.update("""
                UPDATE student_fee_assignments
                SET waived = TRUE,
                    waiver_reason = 'Approved waiver',
                    amount_due = 0.00
                WHERE id = ?
                """, feeAssignmentId);

        mockMvc.perform(post(baseUrl() + "/fee-reminders")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string("0"));

        mockMvc.perform(get(baseUrl()).with(studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void nonAdminCannotSendFeeReminders() throws Exception {
        mockMvc.perform(post(baseUrl() + "/fee-reminders")
                .with(studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotSendFeeReminders() throws Exception {
        mockMvc.perform(post(baseUrl() + "/fee-reminders"))
                .andExpect(status().isUnauthorized());
    }

    private void createOverdueFeeAssignment() {
        LocalDate today = LocalDate.now();

        Long academicYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years (
                    school_id, name, start_date, end_date, is_active
                )
                VALUES (?, ?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "Reminder Academic Year",
                today.minusMonths(4),
                today.plusMonths(8));

        Long classId = jdbcTemplate.queryForObject("""
                INSERT INTO school_classes (
                    school_id, academic_year_id, name, level, stream
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                academicYearId,
                "Basic 1",
                "PRIMARY",
                "A");

        Long enrollmentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_enrollments (
                    student_id, school_class_id, academic_year_id, status
                )
                VALUES (?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                studentId,
                classId,
                academicYearId);

        Long feeStructureId = jdbcTemplate.queryForObject("""
                INSERT INTO fee_structures (
                    school_id, school_class_id, academic_year_id,
                    name, category, amount, currency, due_date
                )
                VALUES (?, ?, ?, 'Tuition Fee', 'TUITION', 1500.00,
                        'GHS', ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                classId,
                academicYearId,
                today.minusDays(10));

        feeAssignmentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_fee_assignments (
                    enrollment_id, fee_structure_id,
                    fee_amount, discount_type, discount_value,
                    discount_amount, amount_due, waived
                )
                VALUES (?, ?, 1500.00, 'NONE', 0.00, 0.00, 1500.00, FALSE)
                RETURNING id
                """,
                Long.class,
                enrollmentId,
                feeStructureId);
    }

    private StudentProfile getStudent() {
        return studentProfileRepository.findByIdAndSchool_Id(studentId, schoolId)
                .orElseThrow();
    }

    private Long createUser(String name, String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO users (full_name, email, password_hash, enabled)
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                name,
                email,
                "test-password-hash");
    }

    private Long createMembership(Long userId, String role) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                userId,
                schoolId,
                role);
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId + "/notifications";
    }
}
