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
class ParentFeePortalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private Long schoolId;
    private Long adminUserId;
    private Long parentUserId;
    private Long studentId;
    private Long unrelatedStudentId;
    private Long assignmentId;

    private JwtRequestPostProcessor adminToken;
    private JwtRequestPostProcessor parentToken;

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
                "Parent Fee School " + suffix,
                "parent-fee-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminUserId = createUser(
                "Admin " + suffix,
                "parent-fee-admin-" + suffix + "@example.com");

        jdbcTemplate.update("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'SCHOOL_ADMIN', 'ACTIVE')
                """, adminUserId, schoolId);

        adminToken = jwt().jwt(token -> token.claim("userId", adminUserId));

        parentUserId = createUser(
                "Parent " + suffix,
                "parent-fee-parent-" + suffix + "@example.com");

        Long parentMembershipId = jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'PARENT', 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                parentUserId,
                schoolId);

        parentToken = jwt().jwt(token -> token.claim("userId", parentUserId));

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

        Long studentMembershipId = createMembership(
                "STUDENT",
                "Student " + suffix,
                "parent-fee-student-" + suffix + "@example.com");

        studentId = createStudent(
                studentMembershipId, "PARENT-FEE-" + suffix);

        Long unrelatedMembershipId = createMembership(
                "STUDENT",
                "Unlinked Student " + suffix,
                "parent-fee-unlinked-" + suffix + "@example.com");

        unrelatedStudentId = createStudent(
                unrelatedMembershipId, "UNLINKED-" + suffix);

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

        Long feeStructureId = jdbcTemplate.queryForObject("""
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
    void administratorCanRetrievePaginatedStudentGuardians() throws Exception {
        String suffix = UUID.randomUUID().toString();

        Long secondParentId = createUser(
                "Second Parent " + suffix,
                "second-parent-" + suffix + "@example.com");

        Long secondParentMembershipId = jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'PARENT', 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                secondParentId,
                schoolId);

        jdbcTemplate.update("""
                INSERT INTO student_guardians (
                    school_id, student_id, parent_membership_id,
                    relationship, is_primary_contact,
                    is_emergency_contact, can_access_portal
                )
                VALUES (?, ?, ?, 'FATHER', FALSE, TRUE, TRUE)
                """,
                schoolId,
                studentId,
                secondParentMembershipId);

        mockMvc.perform(get("/api/schools/" + schoolId
                        + "/students/" + studentId + "/guardians/page")
                        .param("page", "0")
                        .param("size", "1")
                        .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void parentCannotRetrievePaginatedGuardianList() throws Exception {
        mockMvc.perform(get("/api/schools/" + schoolId
                        + "/students/" + studentId + "/guardians/page")
                        .with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void guardianPaginationCapsPageSizeAtOneHundred() throws Exception {
        mockMvc.perform(get("/api/schools/" + schoolId
                        + "/students/" + studentId + "/guardians/page")
                        .param("page", "0")
                        .param("size", "500")
                        .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void parentCanRetrievePaginatedAttendanceForLinkedStudent() throws Exception {

        mockMvc.perform(get(baseUrl() + "/parent/students/" + studentId
                        + "/attendance/page")
                        .param("page", "0")
                        .param("size", "10")
                        .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void parentCanRetrievePaginatedResultsForLinkedStudent() throws Exception {

        mockMvc.perform(get(baseUrl() + "/parent/students/" + studentId
                        + "/results/page")
                        .param("page", "0")
                        .param("size", "10")
                        .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void parentCannotRetrieveAttendanceForUnlinkedStudent() throws Exception {

        mockMvc.perform(get(baseUrl() + "/parent/students/" + unrelatedStudentId
                        + "/attendance/page")
                        .with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void parentCannotRetrieveResultsForUnlinkedStudent() throws Exception {

        mockMvc.perform(get(baseUrl() + "/parent/students/" + unrelatedStudentId
                        + "/results/page")
                        .with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void parentCanViewLinkedStudentFeesAndPaymentHistory() throws Exception {
        recordPayment("500.00");

        mockMvc.perform(get(feesUrl(studentId)).with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(studentId))
                .andExpect(jsonPath("$.admissionNumber")
                        .value(org.hamcrest.Matchers.startsWith("PARENT-FEE-")))
                .andExpect(jsonPath("$.feeAssignments.length()").value(1))
                .andExpect(jsonPath("$.feeAssignments[0].assignment.feeName")
                        .value("Tuition Fee"))
                .andExpect(jsonPath("$.feeAssignments[0].balance.totalPaid")
                        .value(500.00))
                .andExpect(jsonPath("$.feeAssignments[0].balance.outstandingBalance")
                        .value(1000.00))
                .andExpect(jsonPath("$.feeAssignments[0].payments.length()")
                        .value(1))
                .andExpect(jsonPath("$.feeAssignments[0].payments[0].status")
                        .value("COMPLETED"));
    }

    @Test
    void voidedPaymentsRemainVisibleButDoNotReduceBalance() throws Exception {
        recordPayment("500.00");
        Long paymentId = recordPaymentAndGetId("200.00");

        mockMvc.perform(post(baseUrl() + "/payments/" + paymentId + "/void")
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        objectMapper.createObjectNode()
                                .put("reason", "Incorrect payment entry"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOIDED"));

        var result = mockMvc.perform(get(feesUrl(studentId)).with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeAssignments[0].balance.totalPaid")
                        .value(500.00))
                .andExpect(jsonPath("$.feeAssignments[0].balance.outstandingBalance")
                        .value(1000.00))
                .andExpect(jsonPath("$.feeAssignments[0].payments.length()")
                        .value(2))
                .andReturn();

        var response = objectMapper.readTree(
                result.getResponse().getContentAsString());

        var payments = response.get("feeAssignments")
                .get(0).get("payments");

        boolean foundVoidedPayment = false;

        for (var payment : payments) {
            if ("VOIDED".equals(payment.get("status").asString())) {
                foundVoidedPayment = true;
                break;
            }
        }

        org.junit.jupiter.api.Assertions.assertTrue(
                foundVoidedPayment,
                "Voided payment should remain visible in payment history.");
    }

    @Test
    void parentCanRetrievePaginatedFeeAssignmentsWithoutNestedPayments()
            throws Exception {

        recordPayment("500.00");
        recordPayment("100.00");

        mockMvc.perform(get(baseUrl() + "/parent/students/" + studentId
                        + "/fees/page")
                        .param("page", "0")
                        .param("size", "1")
                        .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].assignment.feeName")
                        .value("Tuition Fee"))
                .andExpect(jsonPath("$.content[0].balance.totalPaid")
                        .value(600.00))
                .andExpect(jsonPath("$.content[0].payments").doesNotExist())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void parentCanRetrievePaginatedPaymentsForLinkedStudentFeeAssignment()
            throws Exception {

        recordPayment("500.00");
        recordPayment("100.00");

        mockMvc.perform(get(baseUrl() + "/parent/students/" + studentId
                        + "/fees/" + assignmentId + "/payments/page")
                        .param("page", "0")
                        .param("size", "1")
                        .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].assignmentId")
                        .value(assignmentId))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void parentCannotRetrievePaginatedFeesForUnlinkedStudent()
            throws Exception {

        mockMvc.perform(get(baseUrl() + "/parent/students/"
                        + unrelatedStudentId + "/fees/page")
                        .with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void parentCannotRetrievePaymentsForUnlinkedStudent()
            throws Exception {

        mockMvc.perform(get(baseUrl() + "/parent/students/"
                        + unrelatedStudentId + "/fees/" + assignmentId
                        + "/payments/page")
                        .with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void parentCannotRetrieveFeeAssignmentBelongingToAnotherStudent()
            throws Exception {

        mockMvc.perform(get(baseUrl() + "/parent/students/" + studentId
                        + "/fees/999999/payments/page")
                        .with(parentToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void parentCannotViewFeesForUnlinkedStudent() throws Exception {
        mockMvc.perform(get(feesUrl(unrelatedStudentId)).with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void parentCannotViewFeesWhenGuardianPortalAccessIsDisabled()
            throws Exception {

        jdbcTemplate.update("""
                UPDATE student_guardians
                SET can_access_portal = FALSE
                WHERE student_id = ?
                """, studentId);

        mockMvc.perform(get(feesUrl(studentId)).with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotViewParentFees() throws Exception {
        mockMvc.perform(get(feesUrl(studentId)))
                .andExpect(status().isUnauthorized());
    }

    private void recordPayment(String amount) throws Exception {
        mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentRequest(amount)))
                .andExpect(status().isCreated());
    }

    private Long recordPaymentAndGetId(String amount) throws Exception {
        var result = mockMvc.perform(post(paymentUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(paymentRequest(amount)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private String paymentRequest(String amount) throws Exception {
        return objectMapper.writeValueAsString(
                objectMapper.createObjectNode()
                        .put("amount", new BigDecimal(amount))
                        .put("paymentMethod", "CASH")
                        .put("referenceNumber", "PARENT-PORTAL-TEST")
                        .put("notes", "Parent portal integration test")
                        .put("paymentDate", LocalDate.now().toString()));
    }

    private String feesUrl(Long id) {
        return baseUrl() + "/parent/students/" + id + "/fees";
    }

    private String paymentUrl() {
        return baseUrl() + "/payments/assignments/" + assignmentId;
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId;
    }

    private Long createMembership(
            String role, String name, String email) {

        Long userId = createUser(name, email);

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

    private Long createStudent(Long membershipId, String admissionNumber) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles (
                    membership_id, school_id, admission_number
                )
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                membershipId,
                schoolId,
                admissionNumber);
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
