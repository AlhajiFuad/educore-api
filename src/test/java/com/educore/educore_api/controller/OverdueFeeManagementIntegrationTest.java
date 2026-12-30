
package com.educore.educore_api.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OverdueFeeManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private Long schoolId;
    private Long adminUserId;
    private Long studentId;
    private Long classId;
    private Long academicYearId;
    private Long enrollmentId;
    private Long feeStructureId;
    private Long assignmentId;

    private JwtRequestPostProcessor adminToken;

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
                "Overdue School " + suffix,
                "overdue-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminUserId = createUser(
                "Admin " + suffix,
                "overdue-admin-" + suffix + "@example.com");

        jdbcTemplate.update("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'SCHOOL_ADMIN', 'ACTIVE')
                """, adminUserId, schoolId);

        adminToken = jwt().jwt(token -> token.claim("userId", adminUserId));

        academicYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years (
                    school_id, name, start_date, end_date, is_active
                )
                VALUES (?, ?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "2026/2027",
                LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 7, 31));

        classId = jdbcTemplate.queryForObject("""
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

        Long studentUserId = createUser(
                "Overdue Test Student " + suffix,
                "overdue-student-" + suffix + "@example.com");

        Long membershipId = jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'STUDENT', 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                studentUserId,
                schoolId);

        studentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles (
                    membership_id, school_id, admission_number
                )
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                membershipId,
                schoolId,
                "OVD-" + suffix);

        enrollmentId = jdbcTemplate.queryForObject("""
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

        feeStructureId = jdbcTemplate.queryForObject("""
                INSERT INTO fee_structures (
                    school_id, school_class_id, academic_year_id,
                    name, category, amount, currency, due_date
                )
                VALUES (?, ?, ?, ?, 'TUITION', ?, 'GHS', ?)
                RETURNING id
                """,
                Long.class,
                schoolId,
                classId,
                academicYearId,
                "Tuition Fee",
                new BigDecimal("1500.00"),
                LocalDate.now().minusDays(10));

        assignmentId = jdbcTemplate.queryForObject("""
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

    @Test
    void overdueReportIncludesPartiallyPaidFees() throws Exception {
        recordPayment("400.00");

        mockMvc.perform(get(overdueUrl())
                .param("asOf", LocalDate.now().toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].assignmentId").value(assignmentId))
                .andExpect(jsonPath("$[0].studentId").value(studentId))
                .andExpect(jsonPath("$[0].studentName")
                        .value("Overdue Test Student " + getStudentSuffix()))
                .andExpect(jsonPath("$[0].daysOverdue").value(10))
                .andExpect(jsonPath("$[0].amountDue").value(1500.00))
                .andExpect(jsonPath("$[0].totalPaid").value(400.00))
                .andExpect(jsonPath("$[0].outstandingBalance").value(1100.00))
                .andExpect(jsonPath("$[0].currency").value("GHS"));
    }

    @Test
    void fullyPaidFeeIsNotIncluded() throws Exception {
        recordPayment("1500.00");

        mockMvc.perform(get(overdueUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void waivedFeeIsNotIncluded() throws Exception {
        jdbcTemplate.update("""
                UPDATE student_fee_assignments
                SET waived = TRUE,
                    amount_due = 0,
                    waiver_reason = 'Approved fee waiver'
                WHERE id = ?
                """, assignmentId);

        mockMvc.perform(get(overdueUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void feeDueTodayIsNotOverdue() throws Exception {
        updateDueDate(LocalDate.now());

        mockMvc.perform(get(overdueUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void feeWithFutureDueDateIsNotOverdue() throws Exception {
        updateDueDate(LocalDate.now().plusDays(5));

        mockMvc.perform(get(overdueUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void feeWithoutDueDateIsNotOverdue() throws Exception {
        updateDueDate(null);

        mockMvc.perform(get(overdueUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void voidedPaymentDoesNotReduceOutstandingBalance() throws Exception {
        Long paymentId = recordPaymentAndGetId("400.00");

        mockMvc.perform(post(paymentsUrl() + "/" + paymentId + "/void")
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        objectMapper.createObjectNode()
                                .put("reason", "Incorrect payment entry"))))
                .andExpect(status().isOk());

        mockMvc.perform(get(overdueUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].totalPaid").value(0.00))
                .andExpect(jsonPath("$[0].outstandingBalance").value(1500.00));
    }

    @Test
    void historicalAsOfDateDeterminesDaysOverdue() throws Exception {
        LocalDate dueDate = LocalDate.of(2026, 12, 1);
        LocalDate reportDate = LocalDate.of(2026, 12, 11);

        updateDueDate(dueDate);

        mockMvc.perform(get(overdueUrl())
                .param("asOf", reportDate.toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].daysOverdue").value(10))
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-01"));
    }

    @Test
    void overdueReportCanBeFilteredByAcademicYearAndClass() throws Exception {
        mockMvc.perform(get(overdueUrl())
                .param("academicYearId", academicYearId.toString())
                .param("classId", classId.toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get(overdueUrl())
                .param("academicYearId", "-1")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void userWithoutSchoolMembershipCannotViewOverdueFees() throws Exception {
        String suffix = UUID.randomUUID().toString();

        Long unrelatedUserId = createUser(
                "Unrelated User",
                "unrelated-overdue-" + suffix + "@example.com");

        JwtRequestPostProcessor unrelatedToken =
                jwt().jwt(token -> token.claim("userId", unrelatedUserId));

        mockMvc.perform(get(overdueUrl()).with(unrelatedToken))
                .andExpect(status().isForbidden());
    }

    private void recordPayment(String amount) throws Exception {
        mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        objectMapper.createObjectNode()
                                .put("amount", new BigDecimal(amount))
                                .put("paymentMethod", "CASH")
                                .put("paymentDate", LocalDate.now().minusDays(1).toString()))))
                .andExpect(status().isCreated());
    }

    private Long recordPaymentAndGetId(String amount) throws Exception {
        var result = mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        objectMapper.createObjectNode()
                                .put("amount", new BigDecimal(amount))
                                .put("paymentMethod", "CASH")
                                .put("paymentDate", LocalDate.now().minusDays(1).toString()))))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private void updateDueDate(LocalDate dueDate) {
        jdbcTemplate.update(
                "UPDATE fee_structures SET due_date = ? WHERE id = ?",
                dueDate,
                feeStructureId);
    }

    private String overdueUrl() {
        return baseUrl() + "/financial-reports/overdue";
    }

    private String paymentUrl() {
        return paymentsUrl() + "/assignments/" + assignmentId;
    }

    private String paymentsUrl() {
        return baseUrl() + "/payments";
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId;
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

    private String getStudentSuffix() {
        return jdbcTemplate.queryForObject("""
                SELECT u.full_name
                FROM student_profiles sp
                JOIN school_memberships sm ON sm.id = sp.membership_id
                JOIN users u ON u.id = sm.user_id
                WHERE sp.id = ?
                """,
                String.class,
                studentId).replace("Overdue Test Student ", "");
    }
}
