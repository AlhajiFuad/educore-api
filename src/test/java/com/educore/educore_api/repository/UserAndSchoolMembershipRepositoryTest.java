package com.educore.educore_api.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.educore.educore_api.entity.School;
import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.entity.User;
import com.educore.educore_api.enums.MembershipStatus;
import com.educore.educore_api.enums.SchoolRole;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class UserAndSchoolMembershipRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SchoolRepository schoolRepository;

    @Autowired
    private SchoolMembershipRepository membershipRepository;

    private User createUser(String name, String email) {
        User user = new User(
                name,
                email,
                "test-password-hash",
                null
        );

        return userRepository.saveAndFlush(user);
    }

    private School createSchool(String name, String email) {
        School school = new School(
                name,
                email,
                "0551234567",
                "Test Address",
                "Greater Accra",
                "Accra"
        );

        return schoolRepository.saveAndFlush(school);
    }

    private SchoolMembership createMembership(
            User user,
            School school,
            SchoolRole role
    ) {
        SchoolMembership membership = new SchoolMembership(
                user,
                school,
                role,
                MembershipStatus.ACTIVE
        );

        return membershipRepository.saveAndFlush(membership);
    }

    @Test
    void findByEmailIgnoreCaseShouldReturnUser() {
        User user = createUser(
                "John Mensah",
                "john@example.com"
        );

        var result = userRepository.findByEmailIgnoreCase(
                "JOHN@EXAMPLE.COM"
        );

        assertTrue(result.isPresent());
        assertEquals(user.getId(), result.get().getId());
    }

    @Test
    void existsByEmailIgnoreCaseShouldReturnCorrectResult() {
        createUser(
                "Mary Mensah",
                "mary@example.com"
        );

        assertTrue(
                userRepository.existsByEmailIgnoreCase(
                        "MARY@EXAMPLE.COM"
                )
        );

        assertFalse(
                userRepository.existsByEmailIgnoreCase(
                        "unknown@example.com"
                )
        );
    }

    @Test
    void findByUserAndSchoolShouldReturnMembership() {
        User user = createUser(
                "Kwame Asante",
                "kwame@example.com"
        );

        School school = createSchool(
                "Accra Test Academy",
                "accra-test@example.com"
        );

        SchoolMembership membership = createMembership(
                user,
                school,
                SchoolRole.TEACHER
        );

        var result = membershipRepository
                .findByUser_IdAndSchool_Id(
                        user.getId(),
                        school.getId()
                );

        assertTrue(result.isPresent());
        assertEquals(membership.getId(), result.get().getId());
        assertEquals(SchoolRole.TEACHER, result.get().getRole());
    }

    @Test
    void findAllByUserIdShouldReturnAllUserMemberships() {
        User user = createUser(
                "Ama Boateng",
                "ama@example.com"
        );

        School schoolOne = createSchool(
                "School One",
                "school-one@example.com"
        );

        School schoolTwo = createSchool(
                "School Two",
                "school-two@example.com"
        );

        createMembership(user, schoolOne, SchoolRole.TEACHER);
        createMembership(user, schoolTwo, SchoolRole.PARENT);

        List<SchoolMembership> memberships =
                membershipRepository.findAllByUser_Id(user.getId());

        assertEquals(2, memberships.size());
    }

    @Test
    void findAllBySchoolIdShouldReturnAllSchoolMembers() {
        School school = createSchool(
                "Test International School",
                "test-international@example.com"
        );

        User teacher = createUser(
                "Teacher One",
                "teacher-one@example.com"
        );

        User student = createUser(
                "Student One",
                "student-one@example.com"
        );

        createMembership(teacher, school, SchoolRole.TEACHER);
        createMembership(student, school, SchoolRole.STUDENT);

        List<SchoolMembership> memberships =
                membershipRepository.findAllBySchool_Id(school.getId());

        assertEquals(2, memberships.size());
    }

    @Test
    void existsByUserAndSchoolShouldReturnCorrectResult() {
        User user = createUser(
                "Akosua Mensah",
                "akosua@example.com"
        );

        School school = createSchool(
                "Akosua Test School",
                "akosua-school@example.com"
        );

        createMembership(user, school, SchoolRole.PARENT);

        assertTrue(
                membershipRepository.existsByUser_IdAndSchool_Id(
                        user.getId(),
                        school.getId()
                )
        );
    }

    @Test
    void shouldPreventDuplicateMembershipForSameUserAndSchool() {
        User user = createUser(
                "Kofi Mensah",
                "kofi@example.com"
        );

        School school = createSchool(
                "Kofi Test School",
                "kofi-school@example.com"
        );

        createMembership(user, school, SchoolRole.TEACHER);

        SchoolMembership duplicate = new SchoolMembership(
                user,
                school,
                SchoolRole.PARENT,
                MembershipStatus.ACTIVE
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> membershipRepository.saveAndFlush(duplicate)
        );
    }
}