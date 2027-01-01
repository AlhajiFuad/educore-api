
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
class FinancialReportManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private Long schoolId;
    private Long adminUserId;
    private Long studentId;
    private Long academicYearId;
    private Long classId;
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
                "Report School " + suffix,
                "report-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminUserId = createUser(
                "Report Admin " + suffix,
                "report-admin-" + suffix + "@example.com");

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
                "Report Student " + suffix,
                "report-student-" + suffix + "@example.com");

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
                "RPT-" + suffix);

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
                    name, category, amount, currency
                )
                VALUES (?, ?, ?, ?, 'TUITION', ?, 'GHS')
                RETURNING id
                """,
                Long.class,
                schoolId,
                classId,
                academicYearId,
                "Tuition Fee",
                new BigDecimal("1500.00"));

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
    void summaryCalculatesPartialPaymentsAndOutstandingBalance()
            throws Exception {

        recordPayment("500.00", "CASH", LocalDate.now());

        mockMvc.perform(get(summaryUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentCount").value(1))
                .andExpect(jsonPath("$.waivedAssignmentCount").value(0))
                .andExpect(jsonPath("$.totalOriginalFees").value(1500.00))
                .andExpect(jsonPath("$.totalDiscounts").value(0.00))
                .andExpect(jsonPath("$.totalAmountDue").value(1500.00))
                .andExpect(jsonPath("$.collectedInPeriod").value(500.00))
                .andExpect(jsonPath("$.currentOutstandingBalance").value(1000.00))
                .andExpect(jsonPath("$.currency").value("GHS"));
    }

    @Test
    void voidedPaymentsAreExcludedFromCollectionsAndRestoreOutstandingBalance()
            throws Exception {

        Long paymentId = recordPaymentAndGetId(
                "400.00", "CASH", LocalDate.now());

        mockMvc.perform(post(paymentsUrl() + "/" + paymentId + "/void")
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        objectMapper.createObjectNode()
                                .put("reason", "Incorrect payment entry"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOIDED"));

        mockMvc.perform(get(summaryUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collectedInPeriod").value(0.00))
                .andExpect(jsonPath("$.currentOutstandingBalance").value(1500.00));
    }

    @Test
    void paymentMethodSummaryRespectsDateRange()
            throws Exception {

        recordPayment(
                "200.00",
                "CASH",
                LocalDate.now().minusDays(2));

        recordPayment(
                "300.00",
                "MOBILE_MONEY",
                LocalDate.now());

        mockMvc.perform(get(reportsUrl() + "/payment-methods")
                .param("from", LocalDate.now().toString())
                .param("to", LocalDate.now().toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].paymentMethod").value("MOBILE_MONEY"))
                .andExpect(jsonPath("$[0].transactionCount").value(1))
                .andExpect(jsonPath("$[0].totalCollected").value(300.00));
    }

    @Test
    void summaryCanBeFilteredByAcademicYearAndClass()
            throws Exception {

        recordPayment("250.00", "CASH", LocalDate.now());

        mockMvc.perform(get(summaryUrl())
                .param("academicYearId", academicYearId.toString())
                .param("classId", classId.toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignmentCount").value(1))
                .andExpect(jsonPath("$.totalAmountDue").value(1500.00))
                .andExpect(jsonPath("$.collectedInPeriod").value(250.00));
    }

    @Test
    void classSummaryReturnsClassCollectionTotals()
            throws Exception {

        recordPayment("600.00", "CASH", LocalDate.now());

        mockMvc.perform(get(reportsUrl() + "/classes")
                .param("academicYearId", academicYearId.toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].classId").value(classId))
                .andExpect(jsonPath("$[0].className").value("Basic 1"))
                .andExpect(jsonPath("$[0].assignmentCount").value(1))
                .andExpect(jsonPath("$[0].totalAmountDue").value(1500.00))
                .andExpect(jsonPath("$[0].collectedInPeriod").value(600.00))
                .andExpect(jsonPath("$[0].currentOutstandingBalance").value(900.00));
    }

    @Test
    void outstandingReportReturnsStudentsWithUnpaidBalances()
            throws Exception {

        recordPayment("400.00", "CASH", LocalDate.now());

        mockMvc.perform(get(reportsUrl() + "/students/outstanding")
                .param("academicYearId", academicYearId.toString())
                .param("classId", classId.toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(studentId))
                .andExpect(jsonPath("$[0].admissionNumber").isNotEmpty())
                .andExpect(jsonPath("$[0].totalAmountDue").value(1500.00))
                .andExpect(jsonPath("$[0].totalPaid").value(400.00))
                .andExpect(jsonPath("$[0].outstandingBalance").value(1100.00))
                .andExpect(jsonPath("$[0].currency").value("GHS"));
    }

    @Test
    void fullyPaidStudentDoesNotAppearInOutstandingReport()
            throws Exception {

        recordPayment("1500.00", "CASH", LocalDate.now());

        mockMvc.perform(get(reportsUrl() + "/students/outstanding")
                .param("academicYearId", academicYearId.toString())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }


    @Test
    void classSummaryPaginationReturnsPageMetadataAndTotals()
            throws Exception {

        recordPayment("600.00", "CASH", LocalDate.now());

        mockMvc.perform(get(reportsUrl() + "/classes/page")
                .param("academicYearId", academicYearId.toString())
                .param("page", "0")
                .param("size", "1")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].classId").value(classId))
                .andExpect(jsonPath("$.content[0].totalAmountDue").value(1500.00))
                .andExpect(jsonPath("$.content[0].collectedInPeriod").value(600.00))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void outstandingReportPaginationReturnsAggregatedStudentBalances()
            throws Exception {

        recordPayment("400.00", "CASH", LocalDate.now());

        mockMvc.perform(get(reportsUrl() + "/students/outstanding/page")
                .param("academicYearId", academicYearId.toString())
                .param("classId", classId.toString())
                .param("page", "0")
                .param("size", "1")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].studentId").value(studentId))
                .andExpect(jsonPath("$.content[0].totalAmountDue").value(1500.00))
                .andExpect(jsonPath("$.content[0].totalPaid").value(400.00))
                .andExpect(jsonPath("$.content[0].outstandingBalance").value(1100.00))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void overdueReportPaginationReturnsOnlyUnpaidOverdueAssignments()
            throws Exception {

        jdbcTemplate.update("""
                UPDATE fee_structures
                SET due_date = ?
                WHERE id = ?
                """, LocalDate.now().minusDays(10), feeStructureId);

        recordPayment("400.00", "CASH", LocalDate.now());

        mockMvc.perform(get(reportsUrl() + "/overdue/page")
                .param("academicYearId", academicYearId.toString())
                .param("classId", classId.toString())
                .param("asOf", LocalDate.now().toString())
                .param("page", "0")
                .param("size", "1")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].assignmentId").value(assignmentId))
                .andExpect(jsonPath("$.content[0].amountDue").value(1500.00))
                .andExpect(jsonPath("$.content[0].totalPaid").value(400.00))
                .andExpect(jsonPath("$.content[0].outstandingBalance").value(1100.00))
                .andExpect(jsonPath("$.content[0].daysOverdue").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    void userWithoutSchoolMembershipCannotAccessFinancialReports()
            throws Exception {

        String suffix = UUID.randomUUID().toString();

        Long unrelatedUserId = createUser(
                "Unrelated User",
                "unrelated-report-" + suffix + "@example.com");

        JwtRequestPostProcessor unrelatedToken =
                jwt().jwt(token -> token.claim("userId", unrelatedUserId));

        mockMvc.perform(get(summaryUrl()).with(unrelatedToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(reportsUrl() + "/classes")
                .with(unrelatedToken))
                .andExpect(status().isForbidden());
    }

    private void recordPayment(
            String amount,
            String method,
            LocalDate paymentDate) throws Exception {

        mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentRequest(amount, method, paymentDate)))
                .andExpect(status().isCreated());
    }

    private Long recordPaymentAndGetId(
            String amount,
            String method,
            LocalDate paymentDate) throws Exception {

        var result = mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentRequest(amount, method, paymentDate)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private String paymentRequest(
            String amount,
            String method,
            LocalDate paymentDate) throws Exception {

        return objectMapper.writeValueAsString(
                objectMapper.createObjectNode()
                        .put("amount", new BigDecimal(amount))
                        .put("paymentMethod", method)
                        .put("referenceNumber", "REPORT-TEST-REF")
                        .put("notes", "Financial report integration test")
                        .put("paymentDate", paymentDate.toString()));
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId;
    }

    private String paymentsUrl() {
        return baseUrl() + "/payments";
    }

    private String paymentUrl() {
        return paymentsUrl() + "/assignments/" + assignmentId;
    }

    private String reportsUrl() {
        return baseUrl() + "/financial-reports";
    }

    private String summaryUrl() {
        return reportsUrl() + "/summary";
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
}
