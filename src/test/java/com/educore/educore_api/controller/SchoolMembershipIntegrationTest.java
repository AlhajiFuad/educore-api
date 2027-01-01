
package com.educore.educore_api.controller;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SchoolMembershipIntegrationTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private JdbcTemplate jdbcTemplate;

        private Long schoolId;
        private Long adminId;
        private String adminEmail;

        private final List<String> schoolEmails = new ArrayList<>();
        private final List<String> userEmails = new ArrayList<>();

        @BeforeEach
        void setUp() {

                String schoolEmail = uniqueEmail("school");
                adminEmail = uniqueEmail("admin");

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
                                "Membership Test Academy",
                                schoolEmail,
                                "0551234567",
                                "Test Address",
                                "Greater Accra",
                                "Accra");

                adminId = createUser(
                                "Test School Administrator",
                                adminEmail,
                                true);

                createMembership(
                                adminId,
                                schoolId,
                                "SCHOOL_ADMIN",
                                "ACTIVE");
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
                                        DELETE FROM school_memberships
                                        WHERE user_id = (
                                            SELECT id FROM users WHERE email = ?
                                        )
                                        """, email);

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
        void schoolAdministratorCanListOwnMemberships() throws Exception {

                mockMvc.perform(get(membershipUrl())
                                .with(userJwt(adminId)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].email").value(adminEmail))
                                .andExpect(jsonPath("$[0].role").value("SCHOOL_ADMIN"));
        }

        @Test
        void administratorFromAnotherSchoolCannotListMemberships()
                        throws Exception {

                Long otherSchoolId = createAnotherSchool();
                Long otherAdminId = createUser(
                                "Other School Administrator",
                                uniqueEmail("other-admin"),
                                true);

                createMembership(
                                otherAdminId,
                                otherSchoolId,
                                "SCHOOL_ADMIN",
                                "ACTIVE");

                mockMvc.perform(get(membershipUrl())
                                .with(userJwt(otherAdminId)))
                                .andExpect(status().isForbidden());
        }

        @Test
        void teacherCannotManageMemberships() throws Exception {

                Long teacherId = createUser(
                                "Test Teacher",
                                uniqueEmail("teacher"),
                                true);

                createMembership(
                                teacherId,
                                schoolId,
                                "TEACHER",
                                "ACTIVE");

                mockMvc.perform(get(membershipUrl())
                                .with(userJwt(teacherId)))
                                .andExpect(status().isForbidden());
        }

        @Test
        void administratorCanInviteExistingUser() throws Exception {

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited Teacher",
                                invitedEmail,
                                true);

                mockMvc.perform(post(membershipUrl())
                                .with(userJwt(adminId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                    "email": "%s",
                                                    "role": "TEACHER"
                                                }
                                                """.formatted(invitedEmail)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.email").value(invitedEmail))
                                .andExpect(jsonPath("$.role").value("TEACHER"))
                                .andExpect(jsonPath("$.status").value("INVITED"));

                Integer count = jdbcTemplate.queryForObject("""
                                SELECT COUNT(*)
                                FROM school_memberships
                                WHERE user_id = ? AND school_id = ?
                                  AND role = 'TEACHER' AND status = 'INVITED'
                                """,
                                Integer.class,
                                invitedUserId,
                                schoolId);

                org.junit.jupiter.api.Assertions.assertEquals(1, count);
        }

        @Test
        void duplicateMembershipIsRejected() throws Exception {

                mockMvc.perform(post(membershipUrl())
                                .with(userJwt(adminId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                    "email": "%s",
                                                    "role": "TEACHER"
                                                }
                                                """.formatted(adminEmail)))
                                .andExpect(status().isConflict());
        }

        @Test
        void disabledUserCannotBeInvited() throws Exception {

                String disabledEmail = uniqueEmail("disabled");

                createUser(
                                "Disabled User",
                                disabledEmail,
                                false);

                mockMvc.perform(post(membershipUrl())
                                .with(userJwt(adminId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                    "email": "%s",
                                                    "role": "TEACHER"
                                                }
                                                """.formatted(disabledEmail)))
                                .andExpect(status().isConflict());
        }

        @Test
        void administratorCanUpdateMembershipRoleAndStatus()
                        throws Exception {

                Long teacherId = createUser(
                                "Teacher To Update",
                                uniqueEmail("update-teacher"),
                                true);

                Long membershipId = createMembership(
                                teacherId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(put(
                                membershipUrl() + "/" + membershipId)
                                .with(userJwt(adminId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                    "role": "STUDENT",
                                                    "status": "ACTIVE"
                                                }
                                                """))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.role").value("STUDENT"))
                                .andExpect(jsonPath("$.status").value("ACTIVE"));
        }

        @Test
        void cannotDemoteLastActiveAdministrator() throws Exception {

                Long membershipId = findMembershipId(adminId);

                mockMvc.perform(put(
                                membershipUrl() + "/" + membershipId)
                                .with(userJwt(adminId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                                {
                                                    "role": "TEACHER",
                                                    "status": "ACTIVE"
                                                }
                                                """))
                                .andExpect(status().isConflict());
        }

        @Test
        void cannotRemoveLastActiveAdministrator() throws Exception {

                Long membershipId = findMembershipId(adminId);

                mockMvc.perform(delete(
                                membershipUrl() + "/" + membershipId)
                                .with(userJwt(adminId)))
                                .andExpect(status().isConflict());
        }

        @Test
        void invitedUserCanAcceptOwnInvitation() throws Exception {

                String invitedEmail = uniqueEmail("invited-teacher");

                Long invitedUserId = createUser(
                                "Invited Teacher",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/accept")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.email").value(invitedEmail))
                                .andExpect(jsonPath("$.role").value("TEACHER"))
                                .andExpect(jsonPath("$.status").value("ACTIVE"));
        }

        @Test
        void userCannotAcceptAnotherUsersInvitation() throws Exception {

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited User",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/accept")
                                .with(userJwt(adminId)))
                                .andExpect(status().isNotFound());

                Integer count = jdbcTemplate.queryForObject("""
                                SELECT COUNT(*)
                                FROM school_memberships
                                WHERE id = ? AND status = 'INVITED'
                                """,
                                Integer.class,
                                membershipId);

                org.junit.jupiter.api.Assertions.assertEquals(1, count);
        }

        @Test
        void cannotAcceptAnInvitationMoreThanOnce() throws Exception {

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited User",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/accept")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isOk());

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/accept")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isConflict());
        }

        @Test
        void disabledUserCannotAcceptInvitation() throws Exception {

                String disabledEmail = uniqueEmail("disabled");
                Long disabledUserId = createUser(
                                "Disabled User",
                                disabledEmail,
                                false);

                Long membershipId = createMembership(
                                disabledUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/accept")
                                .with(userJwt(disabledUserId)))
                                .andExpect(status().isConflict());
        }

        @Test
        void userCannotAcceptInvitationFromAnotherSchool() throws Exception {

                Long otherSchoolId = createAnotherSchool();

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited User",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                otherSchoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/accept")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isNotFound());
        }

        @Test
        void invitedUserCanDeclineOwnInvitation() throws Exception {

                String invitedEmail = uniqueEmail("declined-teacher");

                Long invitedUserId = createUser(
                                "Invited Teacher",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/decline")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.email").value(invitedEmail))
                                .andExpect(jsonPath("$.role").value("TEACHER"))
                                .andExpect(jsonPath("$.status").value("DECLINED"));
        }

        @Test
        void userCannotDeclineAnotherUsersInvitation() throws Exception {

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited User",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/decline")
                                .with(userJwt(adminId)))
                                .andExpect(status().isNotFound());

                Integer count = jdbcTemplate.queryForObject("""
                                SELECT COUNT(*)
                                FROM school_memberships
                                WHERE id = ? AND status = 'INVITED'
                                """,
                                Integer.class,
                                membershipId);

                org.junit.jupiter.api.Assertions.assertEquals(1, count);
        }

        @Test
        void cannotDeclineAnInvitationMoreThanOnce() throws Exception {

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited User",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/decline")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isOk());

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/decline")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isConflict());
        }

        @Test
        void cannotDeclineAnAlreadyAcceptedInvitation() throws Exception {

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited User",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "ACTIVE");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/decline")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isConflict());
        }

        @Test
        void declinedInvitationIsPreservedInDatabase() throws Exception {

                String invitedEmail = uniqueEmail("invited");
                Long invitedUserId = createUser(
                                "Invited User",
                                invitedEmail,
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                schoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/decline")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isOk());

                String savedStatus = jdbcTemplate.queryForObject("""
                                SELECT status
                                FROM school_memberships
                                WHERE id = ?
                                """,
                                String.class,
                                membershipId);

                org.junit.jupiter.api.Assertions.assertEquals(
                                "DECLINED",
                                savedStatus);
        }

        @Test
        void platformAdministratorCanManageSchoolMemberships()
                        throws Exception {

                String platformEmail = uniqueEmail("platform-admin");
                Long platformAdminId = createUser(
                                "Platform Administrator",
                                platformEmail,
                                true);

                userEmails.add(platformEmail);

                jdbcTemplate.update("""
                                UPDATE users
                                SET platform_role = 'PLATFORM_ADMIN'
                                WHERE id = ?
                                """,
                                platformAdminId);

                mockMvc.perform(get(membershipUrl())
                                .with(jwt()
                                                .jwt(token -> token
                                                                .claim("userId", platformAdminId)
                                                                .claim("platformRole", "PLATFORM_ADMIN"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].email").value(adminEmail));
        }


        @Test
        void paginatedMembershipsReturnSortedPagesAndMetadata() throws Exception {
                for (int i = 0; i < 3; i++) {
                        Long userId = createUser(
                                        "Pagination User " + i,
                                        uniqueEmail("page-user"),
                                        true);
                        createMembership(userId, schoolId, "TEACHER", "ACTIVE");
                }

                mockMvc.perform(get(membershipUrl() + "/page?page=0&size=2")
                                .with(userJwt(adminId)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content.length()").value(2))
                                .andExpect(jsonPath("$.totalElements").value(4))
                                .andExpect(jsonPath("$.totalPages").value(2))
                                .andExpect(jsonPath("$.number").value(0))
                                .andExpect(jsonPath("$.size").value(2));
        }

        @Test
        void paginatedMembershipsCapPageSizeAtOneHundred() throws Exception {
                mockMvc.perform(get(membershipUrl() + "/page?page=0&size=500")
                                .with(userJwt(adminId)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.size").value(100));
        }

        @Test
        void teacherCannotAccessPaginatedMemberships() throws Exception {
                Long teacherId = createUser(
                                "Pagination Unauthorized Teacher",
                                uniqueEmail("page-teacher"),
                                true);
                createMembership(teacherId, schoolId, "TEACHER", "ACTIVE");

                mockMvc.perform(get(membershipUrl() + "/page")
                                .with(userJwt(teacherId)))
                                .andExpect(status().isForbidden());
        }

        @Test
        void paginatedMembershipsRejectNegativePage() throws Exception {
                mockMvc.perform(get(membershipUrl() + "/page?page=-1&size=20")
                                .with(userJwt(adminId)))
                                .andExpect(status().isBadRequest());
        }

        private String membershipUrl() {
                return "/api/schools/" + schoolId + "/memberships";
        }

        private org.springframework.test.web.servlet.request.RequestPostProcessor userJwt(Long userId) {

                return jwt().jwt(token -> token.claim("userId", userId));
        }

        private Long createUser(
                        String fullName,
                        String email,
                        boolean enabled) {

                userEmails.add(email);

                return jdbcTemplate.queryForObject("""
                                INSERT INTO users (
                                    full_name, email, password_hash, enabled
                                )
                                VALUES (?, ?, ?, ?)
                                RETURNING id
                                """,
                                Long.class,
                                fullName,
                                email,
                                "test-password-hash",
                                enabled);
        }

        private Long createAnotherSchool() {

                String email = uniqueEmail("other-school");
                schoolEmails.add(email);

                return jdbcTemplate.queryForObject("""
                                INSERT INTO schools (
                                    name, email, phone_number, address,
                                    region, town, onboarding_status
                                )
                                VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE')
                                RETURNING id
                                """,
                                Long.class,
                                "Other Test Academy",
                                email,
                                "0551234567",
                                "Other Address",
                                "Greater Accra",
                                "Accra");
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

        private Long findMembershipId(Long userId) {

                return jdbcTemplate.queryForObject("""
                                SELECT id
                                FROM school_memberships
                                WHERE user_id = ? AND school_id = ?
                                """,
                                Long.class,
                                userId,
                                schoolId);
        }

        private String uniqueEmail(String prefix) {
                return prefix + "-" + UUID.randomUUID() + "@example.com";
        }

        @Test
        void cannotDeclineInvitationFromAnotherSchool() throws Exception {

                Long otherSchoolId = createAnotherSchool();

                Long invitedUserId = createUser(
                                "Invited User",
                                uniqueEmail("invited"),
                                true);

                Long membershipId = createMembership(
                                invitedUserId,
                                otherSchoolId,
                                "TEACHER",
                                "INVITED");

                mockMvc.perform(post(
                                membershipUrl() + "/" + membershipId + "/decline")
                                .with(userJwt(invitedUserId)))
                                .andExpect(status().isNotFound());
        }
}
