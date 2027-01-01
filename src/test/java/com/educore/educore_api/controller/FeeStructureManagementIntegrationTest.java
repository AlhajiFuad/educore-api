
package com.educore.educore_api.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FeeStructureManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private Long schoolId;
    private Long adminUserId;
    private Long classId;
    private Long academicYearId;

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
                "Test School " + suffix,
                "school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminUserId = jdbcTemplate.queryForObject("""
                INSERT INTO users (
                    full_name, email, password_hash, enabled
                )
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                "Test Admin",
                "admin-" + suffix + "@example.com",
                "test-password-hash");

        jdbcTemplate.update("""
                INSERT INTO school_memberships (
                    user_id, school_id, role, status
                )
                VALUES (?, ?, 'SCHOOL_ADMIN', 'ACTIVE')
                """,
                adminUserId,
                schoolId);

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

        adminToken = jwt().jwt(token -> token.claim("userId", adminUserId));
    }

    @Test
    void schoolAdminCanCreateListUpdateAndDeleteFeeStructure() throws Exception {
        String createBody = feeRequest(
                classId,
                academicYearId,
                "Tuition Fee",
                "TUITION",
                "First term tuition",
                "1500.00");

        MvcResult createResult = mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tuition Fee"))
                .andExpect(jsonPath("$.category").value("TUITION"))
                .andExpect(jsonPath("$.currency").value("GHS"))
                .andReturn();

        JsonNode response = objectMapper.readTree(
                createResult.getResponse().getContentAsString());
        long feeId = response.get("id").asLong();

        mockMvc.perform(get(baseUrl())
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Tuition Fee"));

        String updateBody = feeRequest(
                classId,
                academicYearId,
                "Updated Tuition Fee",
                "TUITION",
                "Updated tuition amount",
                "1800.00");

        mockMvc.perform(put(baseUrl() + "/" + feeId)
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Tuition Fee"));

        mockMvc.perform(delete(baseUrl() + "/" + feeId)
                .with(adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void schoolAdminCanRetrieveFeeStructuresForAClass() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(feeRequest(
                        classId,
                        academicYearId,
                        "Feeding Fee",
                        "FEEDING",
                        "Term feeding",
                        "500.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(get(baseUrl() + "/classes/" + classId)
                .with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Feeding Fee"));
    }

    @Test
    void schoolAdminCanRetrievePaginatedFeeStructures() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(feeRequest(
                        classId, academicYearId,
                        "Tuition Fee", "TUITION", "Tuition", "1500.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(feeRequest(
                        classId, academicYearId,
                        "Feeding Fee", "FEEDING", "Feeding", "500.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(get(baseUrl() + "/page")
                .with(adminToken)
                .param("page", "0")
                .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.number").value(0));

        mockMvc.perform(get(baseUrl() + "/classes/" + classId + "/page")
                .with(adminToken)
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(get(baseUrl() + "/page")
                .with(adminToken)
                .param("page", "-1"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(baseUrl() + "/classes/" + classId + "/page")
                .with(adminToken)
                .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateFeeStructureNameIsRejected() throws Exception {
        String body = feeRequest(
                classId,
                academicYearId,
                "Tuition Fee",
                "TUITION",
                "Tuition",
                "1500.00");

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
    void mismatchedClassAndAcademicYearAreRejected() throws Exception {
        Long anotherAcademicYearId = jdbcTemplate.queryForObject("""
                INSERT INTO academic_years (
                    school_id, name, start_date, end_date, is_active
                )
                VALUES (?, ?, ?, ?, FALSE)
                RETURNING id
                """,
                Long.class,
                schoolId,
                "2025/2026",
                LocalDate.of(2025, 9, 1),
                LocalDate.of(2026, 7, 31));

        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(feeRequest(
                        classId,
                        anotherAcademicYearId,
                        "Tuition Fee",
                        "TUITION",
                        "Tuition",
                        "1500.00")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidFeeAmountIsRejected() throws Exception {
        mockMvc.perform(post(baseUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(feeRequest(
                        classId,
                        academicYearId,
                        "Tuition Fee",
                        "TUITION",
                        "Tuition",
                        "0.00")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void userWithoutSchoolMembershipCannotManageFeeStructures() throws Exception {
        String suffix = UUID.randomUUID().toString();

        Long unrelatedUserId = jdbcTemplate.queryForObject("""
                INSERT INTO users (
                    full_name, email, password_hash, enabled
                )
                VALUES (?, ?, ?, TRUE)
                RETURNING id
                """,
                Long.class,
                "Unrelated User",
                "unrelated-" + suffix + "@example.com",
                "test-password-hash");

        JwtRequestPostProcessor unrelatedToken = jwt().jwt(token -> token.claim("userId", unrelatedUserId));

        mockMvc.perform(get(baseUrl())
                .with(unrelatedToken))
                .andExpect(status().isForbidden());
    }

    private String baseUrl() {
        return "/api/schools/" + schoolId + "/fee-structures";
    }

    private String feeRequest(
            Long requestClassId,
            Long requestAcademicYearId,
            String name,
            String category,
            String description,
            String amount) throws Exception {
        return objectMapper.writeValueAsString(
                objectMapper.createObjectNode()
                        .put("classId", requestClassId)
                        .put("academicYearId", requestAcademicYearId)
                        .put("name", name)
                        .put("category", category)
                        .put("description", description)
                        .put("amount", amount)
                        .put("dueDate", "2027-01-31"));
    }
}
