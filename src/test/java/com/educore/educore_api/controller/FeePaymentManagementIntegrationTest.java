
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
class FeePaymentManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private Long schoolId;
    private Long adminUserId;
    private Long studentId;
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
                "Payment School " + suffix,
                "payment-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminUserId = createUser(
                "Admin " + suffix,
                "payment-admin-" + suffix + "@example.com");

        jdbcTemplate.update("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'SCHOOL_ADMIN', 'ACTIVE')
                """, adminUserId, schoolId);

        adminToken = jwt().jwt(token -> token.claim("userId", adminUserId));

        Long academicYearId = jdbcTemplate.queryForObject("""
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

        Long studentUserId = createUser(
                "Student " + suffix,
                "payment-student-" + suffix + "@example.com");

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
                "PAY-" + suffix);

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
    void schoolAdminCanRecordPartialPaymentAndViewBalance() throws Exception {
        recordPayment("500.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(500.00))
                .andExpect(jsonPath("$.paymentMethod").value("CASH"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.receiptNumber").isNotEmpty());

        mockMvc.perform(get(balanceUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeAmount").value(1500.00))
                .andExpect(jsonPath("$.totalPaid").value(500.00))
                .andExpect(jsonPath("$.outstandingBalance").value(1000.00));
    }

    @Test
    void fullPaymentClosesOutstandingBalance() throws Exception {
        recordPayment("1500.00")
                .andExpect(status().isCreated());

        mockMvc.perform(get(balanceUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPaid").value(1500.00))
                .andExpect(jsonPath("$.outstandingBalance").value(0.00));
    }

    @Test
    void overpaymentIsRejected() throws Exception {
        recordPayment("1000.00")
                .andExpect(status().isCreated());

        recordPayment("600.00")
                .andExpect(status().isConflict());

        mockMvc.perform(get(balanceUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPaid").value(1000.00))
                .andExpect(jsonPath("$.outstandingBalance").value(500.00));
    }

    @Test
    void paymentCannotBeRecordedForFutureDate() throws Exception {
        String body = paymentRequest(
                "100.00",
                LocalDate.now().plusDays(1));

        mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void voidingPaymentRestoresOutstandingBalance() throws Exception {
        Long paymentId = recordPaymentAndGetId("400.00");

        mockMvc.perform(post(voidUrl(paymentId))
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(voidRequest("Incorrect payment entry")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOIDED"))
                .andExpect(jsonPath("$.voidReason")
                        .value("Incorrect payment entry"))
                .andExpect(jsonPath("$.voidedByUserId").value(adminUserId));

        mockMvc.perform(get(balanceUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPaid").value(0.00))
                .andExpect(jsonPath("$.outstandingBalance").value(1500.00));
    }

    @Test
    void alreadyVoidedPaymentCannotBeVoidedAgain() throws Exception {
        Long paymentId = recordPaymentAndGetId("300.00");

        mockMvc.perform(post(voidUrl(paymentId))
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(voidRequest("Correction")))
                .andExpect(status().isOk());

        mockMvc.perform(post(voidUrl(paymentId))
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(voidRequest("Second correction")))
                .andExpect(status().isConflict());
    }

    @Test
    void paymentHistoryCanBeRetrievedByAssignmentAndStudent() throws Exception {
        recordPayment("200.00").andExpect(status().isCreated());
        recordPayment("300.00").andExpect(status().isCreated());

        mockMvc.perform(get(paymentsUrl() + "/assignments/" + assignmentId)
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get(paymentsUrl() + "/students/" + studentId)
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get(paymentsUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void userWithoutSchoolMembershipCannotManagePayments() throws Exception {
        String suffix = UUID.randomUUID().toString();

        Long unrelatedUserId = createUser(
                "Unrelated User",
                "unrelated-payment-" + suffix + "@example.com");

        JwtRequestPostProcessor unrelatedToken =
                jwt().jwt(token -> token.claim("userId", unrelatedUserId));

        mockMvc.perform(get(paymentsUrl()).with(unrelatedToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(paymentUrl())
                .with(unrelatedToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentRequest("100.00", LocalDate.now())))
                .andExpect(status().isForbidden());
    }

    @Test
    void assignmentCannotBeUpdatedAfterPaymentHistoryExists() throws Exception {
        recordPayment("200.00").andExpect(status().isCreated());

        mockMvc.perform(put(assignmentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentUpdateRequest()))
                .andExpect(status().isConflict());
    }

    @Test
    void assignmentCannotBeDeletedAfterPaymentHistoryExists() throws Exception {
        recordPayment("200.00").andExpect(status().isCreated());

        mockMvc.perform(delete(assignmentUrl()).with(adminToken))
                .andExpect(status().isConflict());
    }

    @Test
    void assignmentCannotBeDeletedEvenAfterPaymentIsVoided() throws Exception {
        Long paymentId = recordPaymentAndGetId("200.00");

        mockMvc.perform(post(voidUrl(paymentId))
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(voidRequest("Incorrect entry")))
                .andExpect(status().isOk());

        mockMvc.perform(delete(assignmentUrl()).with(adminToken))
                .andExpect(status().isConflict());
    }


    @Test
    void paginatedPaymentViewsReturnCorrectMetadataAndFilters() throws Exception {
        recordPayment("200.00").andExpect(status().isCreated());
        recordPayment("300.00").andExpect(status().isCreated());

        mockMvc.perform(get(paymentsUrl() + "/page")
                .param("page", "0")
                .param("size", "1")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.number").value(0));

        mockMvc.perform(get(paymentsUrl() + "/assignments/" + assignmentId + "/page")
                .param("page", "0")
                .param("size", "10")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get(paymentsUrl() + "/students/" + studentId + "/page")
                .param("page", "0")
                .param("size", "10")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void paginatedPaymentViewsEnforceMaximumPageSize() throws Exception {
        mockMvc.perform(get(paymentsUrl() + "/page")
                .param("page", "0")
                .param("size", "500")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void paginatedPaymentViewsRequireSchoolAuthorization() throws Exception {
        String suffix = UUID.randomUUID().toString();
        Long unrelatedUserId = createUser(
                "Unrelated Payment User",
                "unrelated-page-" + suffix + "@example.com");

        JwtRequestPostProcessor unrelatedToken =
                jwt().jwt(token -> token.claim("userId", unrelatedUserId));

        mockMvc.perform(get(paymentsUrl() + "/page").with(unrelatedToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(paymentsUrl() + "/assignments/" + assignmentId + "/page")
                .with(unrelatedToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(paymentsUrl() + "/students/" + studentId + "/page")
                .with(unrelatedToken))
                .andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions recordPayment(
            String amount) throws Exception {

        return mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentRequest(amount, LocalDate.now())));
    }

    private Long recordPaymentAndGetId(String amount) throws Exception {
        var result = recordPayment(amount)
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private String paymentRequest(
            String amount,
            LocalDate paymentDate) throws Exception {

        return objectMapper.writeValueAsString(
                objectMapper.createObjectNode()
                        .put("amount", new BigDecimal(amount))
                        .put("paymentMethod", "CASH")
                        .put("referenceNumber", "TEST-REF")
                        .put("notes", "Integration test payment")
                        .put("paymentDate", paymentDate.toString()));
    }

    private String voidRequest(String reason) throws Exception {
        return objectMapper.writeValueAsString(
                objectMapper.createObjectNode().put("reason", reason));
    }

    private String assignmentUpdateRequest() throws Exception {
        return objectMapper.writeValueAsString(
                objectMapper.createObjectNode()
                        .put("enrollmentId", enrollmentId)
                        .put("feeStructureId", feeStructureId)
                        .put("discountType", "FIXED")
                        .put("discountValue", "100.00")
                        .put("waived", false));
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

    private String balanceUrl() {
        return paymentUrl() + "/balance";
    }

    private String voidUrl(Long paymentId) {
        return paymentsUrl() + "/" + paymentId + "/void";
    }

    private String assignmentUrl() {
        return baseUrl() + "/fee-assignments/" + assignmentId;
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
