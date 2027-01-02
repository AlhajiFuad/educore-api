package com.educore.educore_api.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
class StudentGuardianIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private Long schoolId;
    private Long adminId;
    private Long parentId;
    private Long parentMembershipId;
    private Long studentId;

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
                "Guardian Test School " + suffix,
                "guardian-school-" + suffix + "@example.com",
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra");

        adminId = createUser(
                "Guardian Admin " + suffix,
                "guardian-admin-" + suffix + "@example.com");

        jdbcTemplate.update("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'SCHOOL_ADMIN', 'ACTIVE')
                """, adminId, schoolId);

        parentId = createUser(
                "Guardian Parent " + suffix,
                "guardian-parent-" + suffix + "@example.com");

        parentMembershipId = jdbcTemplate.queryForObject("""
                INSERT INTO school_memberships (user_id, school_id, role, status)
                VALUES (?, ?, 'PARENT', 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                parentId,
                schoolId);

        studentId = jdbcTemplate.queryForObject("""
                INSERT INTO student_profiles (
                    full_name, membership_id, school_id, admission_number
                )
                VALUES (?, NULL, ?, ?)
                RETURNING id
                """,
                Long.class,
                "Accountless Student " + suffix,
                schoolId,
                "ACC-" + suffix.substring(0, 8));

        adminToken = jwt().jwt(token -> token.claim("userId", adminId));
        parentToken = jwt().jwt(token -> token.claim("userId", parentId));
    }

    @Test
    void administratorCanCreateAndRetrieveGuardian() throws Exception {
        mockMvc.perform(post(guardiansUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createGuardianRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(studentId))
                .andExpect(jsonPath("$.parentMembershipId")
                        .value(parentMembershipId))
                .andExpect(jsonPath("$.parentName").value("Guardian Parent " +
                        jdbcTemplate.queryForObject(
                                "SELECT full_name FROM users WHERE id = ?",
                                String.class, parentId).substring(
                                        "Guardian Parent ".length())))
                .andExpect(jsonPath("$.relationship").value("MOTHER"))
                .andExpect(jsonPath("$.primaryContact").value(true))
                .andExpect(jsonPath("$.canAccessPortal").value(true));

        mockMvc.perform(get(guardiansUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].parentUserId").value(parentId));
    }

    @Test
    void administratorCannotCreateDuplicateGuardianLink() throws Exception {
        addGuardian();

        mockMvc.perform(post(guardiansUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createGuardianRequest()))
                .andExpect(status().isConflict());
    }

    @Test
    void administratorCanUpdateGuardianRelationshipAndAccess() throws Exception {
        Long guardianId = addGuardian();

        String request = objectMapper.createObjectNode()
                .put("relationship", "FATHER")
                .put("primaryContact", false)
                .put("emergencyContact", true)
                .put("canAccessPortal", false)
                .toString();

        mockMvc.perform(put(guardiansUrl() + "/" + guardianId)
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.relationship").value("FATHER"))
                .andExpect(jsonPath("$.primaryContact").value(false))
                .andExpect(jsonPath("$.emergencyContact").value(true))
                .andExpect(jsonPath("$.canAccessPortal").value(false));
    }

    @Test
    void administratorCanRemoveGuardianWithoutDeletingParentAccount()
            throws Exception {
        Long guardianId = addGuardian();

        mockMvc.perform(delete(guardiansUrl() + "/" + guardianId)
                .with(adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(guardiansUrl()).with(adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        Integer remainingParents = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM school_memberships
                WHERE id = ? AND user_id = ? AND role = 'PARENT'
                """,
                Integer.class,
                parentMembershipId,
                parentId);

        org.junit.jupiter.api.Assertions.assertEquals(1, remainingParents);
    }

    @Test
    void parentCanAccessAccountlessStudentAfterGuardianLinkIsCreated()
            throws Exception {
        addGuardian();

        mockMvc.perform(get("/api/schools/" + schoolId
                        + "/parent/students/" + studentId
                        + "/attendance/page")
                        .param("page", "0")
                        .param("size", "10")
                        .with(parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void parentCannotAccessAccountlessStudentWithoutGuardianLink()
            throws Exception {
        mockMvc.perform(get("/api/schools/" + schoolId
                        + "/parent/students/" + studentId
                        + "/attendance/page")
                        .with(parentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void parentCannotManageGuardianRelationships() throws Exception {
        mockMvc.perform(get(guardiansUrl()).with(parentToken))
                .andExpect(status().isForbidden());
    }

    private Long addGuardian() throws Exception {
        var result = mockMvc.perform(post(guardiansUrl())
                .with(adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createGuardianRequest()))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(
                result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private String createGuardianRequest() throws Exception {
        return objectMapper.createObjectNode()
                .put("parentMembershipId", parentMembershipId)
                .put("relationship", "MOTHER")
                .put("primaryContact", true)
                .put("emergencyContact", true)
                .put("canAccessPortal", true)
                .toString();
    }

    private String guardiansUrl() {
        return "/api/schools/" + schoolId
                + "/students/" + studentId + "/guardians";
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
