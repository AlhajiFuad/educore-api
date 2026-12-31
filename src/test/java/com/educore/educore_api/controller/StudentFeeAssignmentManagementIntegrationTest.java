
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
class StudentFeeAssignmentManagementIntegrationTest {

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
    private Long classId;
    private Long academicYearId;
    private Long feeStructureId;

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
                "Assignment School " + suffix,
                "school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminUserId = createUser(
                "Admin " + suffix,
                "admin-" + suffix + "@example.com");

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

        classId = createClass("Basic 1");

        Long studentUserId = createUser(
                "Student " + suffix,
                "student-" + suffix + "@example.com");

        Long studentMembershipId = jdbcTemplate.queryForObject("""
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
                studentMembershipId,
                schoolId,
                "ADM-" + suffix);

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

        feeStructureId = createFeeStructure(
                classId,
                academicYearId,
                "Tuition Fee",
                "TUITION",
                "1500.00");
    }

    @Test
    void schoolAdminCanAssignFeeWithFixedDiscount() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId,
                        feeStructureId,
                        "FIXED",
                        "200.00",
                        false,
                        null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeAmount").value(1500.00))
                .andExpect(jsonPath("$.discountAmount").value(200.00))
                .andExpect(jsonPath("$.amountDue").value(1300.00))
                .andExpect(jsonPath("$.discountType").value("FIXED"))
                .andExpect(jsonPath("$.waived").value(false));
    }

    @Test
    void percentageDiscountIsCalculatedCorrectly() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId,
                        feeStructureId,
                        "PERCENTAGE",
                        "10.00",
                        false,
                        null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discountAmount").value(150.00))
                .andExpect(jsonPath("$.amountDue").value(1350.00));
    }

    @Test
    void schoolAdminCanWaiveAStudentFee() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId,
                        feeStructureId,
                        "NONE",
                        "0.00",
                        true,
                        "Approved financial assistance")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.waived").value(true))
                .andExpect(jsonPath("$.amountDue").value(0.00))
                .andExpect(jsonPath("$.waiverReason")
                        .value("Approved financial assistance"));
    }

    @Test
    void duplicateFeeAssignmentIsRejected() throws Exception {
        String body = request(
                enrollmentId, feeStructureId, "NONE", "0.00", false, null);

        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void feeForDifferentClassCannotBeAssigned() throws Exception {
        Long anotherClassId = createClass("Basic 2");

        Long anotherFeeId = createFeeStructure(
                anotherClassId,
                academicYearId,
                "Basic 2 Tuition",
                "TUITION",
                "1800.00");

        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId,
                        anotherFeeId,
                        "NONE",
                        "0.00",
                        false,
                        null)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void waiverRequiresAReason() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId,
                        feeStructureId,
                        "NONE",
                        "0.00",
                        true,
                        null)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentFeeAssignmentsCanBeRetrievedByStudent() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId,
                        feeStructureId,
                        "NONE",
                        "0.00",
                        false,
                        null)))
                .andExpect(status().isCreated());

        mockMvc.perform(get(baseUrl() + "/students/" + studentId)
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(studentId))
                .andExpect(jsonPath("$[0].feeName").value("Tuition Fee"));
    }


    @Test
    void paginatedFeeAssignmentsReturnCorrectMetadataAndStudentResults() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId, feeStructureId, "NONE", "0.00", false, null)))
                .andExpect(status().isCreated());

        Long secondFeeId = createFeeStructure(
                classId, academicYearId, "Activity Fee", "OTHER", "250.00");

        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request(
                        enrollmentId, secondFeeId, "NONE", "0.00", false, null)))
                .andExpect(status().isCreated());

        mockMvc.perform(get(baseUrl() + "/page")
                .param("page", "0")
                .param("size", "1")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.number").value(0));

        mockMvc.perform(get(baseUrl() + "/students/" + studentId + "/page")
                .param("page", "0")
                .param("size", "10")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void paginatedFeeAssignmentsEnforceMaximumPageSize() throws Exception {
        mockMvc.perform(get(baseUrl() + "/page")
                .param("page", "0")
                .param("size", "500")
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void paginatedFeeAssignmentsRequireSchoolAuthorization() throws Exception {
        String suffix = UUID.randomUUID().toString();
        Long unrelatedUserId = createUser(
                "Unrelated Assignment User",
                "unrelated-assignment-page-" + suffix + "@example.com");

        JwtRequestPostProcessor unrelatedToken =
                jwt().jwt(token -> token.claim("userId", unrelatedUserId));

        mockMvc.perform(get(baseUrl() + "/page").with(unrelatedToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(baseUrl() + "/students/" + studentId + "/page")
                .with(unrelatedToken))
                .andExpect(status().isForbidden());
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

    private Long createClass(String name) {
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
                "PRIMARY",
                "A");
    }

    private Long createFeeStructure(
            Long targetClassId,
            Long targetYearId,
            String name,
            String category,
            String amount) {

        return jdbcTemplate.queryForObject("""
                INSERT INTO fee_structures (
                    school_id, school_class_id, academic_year_id,
                    name, category, amount, currency
                )
                VALUES (?, ?, ?, ?, ?, ?, 'GHS')
                RETURNING id
                """,
                Long.class,
                schoolId,
                targetClassId,
                targetYearId,
                name,
                category,
                new BigDecimal(amount));
    }

    private String request(
            Long targetEnrollmentId,
            Long targetFeeId,
            String discountType,
            String discountValue,
            boolean waived,
            String waiverReason) throws Exception {

        var node = objectMapper.createObjectNode()
                .put("enrollmentId", targetEnrollmentId)
                .put("feeStructureId", targetFeeId)
                .put("discountType", discountType)
                .put("discountValue", discountValue)
                .put("waived", waived);

        if (waiverReason != null) {
            node.put("waiverReason", waiverReason);
        }

        return objectMapper.writeValueAsString(node);
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId + "/fee-assignments";
    }
}
