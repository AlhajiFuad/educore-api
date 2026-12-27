
package com.educore.educore_api.service;

import java.util.List;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.educore.educore_api.entity.School;
import com.educore.educore_api.exception.DuplicateSchoolEmailException;
import com.educore.educore_api.exception.SchoolNotFoundException;
import com.educore.educore_api.repository.SchoolRepository;

class SchoolServiceTest {

    @Mock
    private SchoolRepository schoolRepository;

    @InjectMocks
    private SchoolService schoolService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void registerSchoolShouldSaveAndReturnSchool() {

        // Arrange: Prepare test data
        String email = "test@school.edu.gh";

        School savedSchool = new School(
                "Test School",
                email,
                "0200000000",
                "Test Address",
                "Greater Accra",
                "Accra");

        ReflectionTestUtils.setField(savedSchool, "id", 100L);

        when(schoolRepository.existsByEmailIgnoreCase(email))
                .thenReturn(false);

        when(schoolRepository.saveAndFlush(any(School.class)))
                .thenReturn(savedSchool);

        when(schoolRepository.findById(100L))
                .thenReturn(Optional.of(savedSchool));

        // Act: Call the method being tested
        School result = schoolService.registerSchool(
                "Test School",
                email,
                "0200000000",
                "Test Address",
                "Greater Accra",
                "Accra");

        // Assert: Check the result
        assertNotNull(result);
        assertEquals("Test School", result.getName());
        assertEquals(email, result.getEmail());
        assertEquals(100L, result.getId());

        // Verify: Confirm repository methods were called
        verify(schoolRepository).existsByEmailIgnoreCase(email);
        verify(schoolRepository).saveAndFlush(any(School.class));
        verify(schoolRepository).findById(100L);
        verify(schoolRepository).saveAndFlush(
                argThat(school -> school.getEmail().equals(email)));
    }

    @Test
    void registerSchoolShouldThrowExceptionWhenEmailAlreadyExists() {

        // Arrange
        String email = "existing@school.edu.gh";

        when(schoolRepository.existsByEmailIgnoreCase(email))
                .thenReturn(true);

        // Act and Assert
        assertThrows(
                DuplicateSchoolEmailException.class,
                () -> schoolService.registerSchool(
                        "Another School",
                        email,
                        "0200000000",
                        "Test Address",
                        "Greater Accra",
                        "Accra"));

        // Verify
        verify(schoolRepository).existsByEmailIgnoreCase(email);

        verify(schoolRepository, never())
                .saveAndFlush(any(School.class));
    }

    @Test
    void getSchoolByIdShouldReturnSchoolWhenFound() {

        // Arrange
        School school = new School(
                "Bright Future Academy",
                "bright@school.edu.gh",
                "0551234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        ReflectionTestUtils.setField(school, "id", 1L);

        when(schoolRepository.findById(1L))
                .thenReturn(Optional.of(school));

        // Act
        School result = schoolService.getSchoolById(1L);

        // Assert
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Bright Future Academy", result.getName());

        // Verify
        verify(schoolRepository).findById(1L);
    }

    @Test
    void getSchoolByIdShouldThrowExceptionWhenNotFound() {

        // Arrange
        when(schoolRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act and Assert
        assertThrows(
                SchoolNotFoundException.class,
                () -> schoolService.getSchoolById(999L));

        // Verify
        verify(schoolRepository).findById(999L);
    }

    @Test
    void updateSchoolShouldUpdateSchoolDetails() {

        // Arrange
        School existingSchool = new School(
                "Bright Future Academy",
                "bright@school.edu.gh",
                "0551234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        ReflectionTestUtils.setField(existingSchool, "id", 1L);

        when(schoolRepository.findById(1L))
                .thenReturn(Optional.of(existingSchool));

        when(schoolRepository.existsByEmailIgnoreCaseAndIdNot(
                "new@school.edu.gh", 1L))
                .thenReturn(false);

        when(schoolRepository.save(any(School.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        School result = schoolService.updateSchool(
                1L,
                "Bright Future International School",
                "new@school.edu.gh",
                "0241234567",
                "Madina",
                "Greater Accra",
                "Accra");

        // Assert
        assertEquals(
                "Bright Future International School",
                result.getName());

        assertEquals("new@school.edu.gh", result.getEmail());
        assertEquals("0241234567", result.getPhoneNumber());
        assertEquals("Madina", result.getAddress());

        // Verify
        verify(schoolRepository).findById(1L);
        verify(schoolRepository).save(existingSchool);
    }

    @Test
    void updateSchoolShouldThrowExceptionWhenEmailBelongsToAnotherSchool() {

        // Arrange
        School existingSchool = new School(
                "Bright Future Academy",
                "bright@school.edu.gh",
                "0551234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        ReflectionTestUtils.setField(existingSchool, "id", 1L);

        when(schoolRepository.findById(1L))
                .thenReturn(Optional.of(existingSchool));

        when(schoolRepository.existsByEmailIgnoreCaseAndIdNot(
                "another@school.edu.gh", 1L))
                .thenReturn(true);

        // Act and Assert
        assertThrows(
                DuplicateSchoolEmailException.class,
                () -> schoolService.updateSchool(
                        1L,
                        "Bright Future Academy",
                        "another@school.edu.gh",
                        "0551234567",
                        "East Legon",
                        "Greater Accra",
                        "Accra"));

        // Verify
        verify(schoolRepository, never())
                .save(any(School.class));
    }

    @Test
    void deleteSchoolShouldDeleteSchoolWhenFound() {

        // Arrange
        School school = new School(
                "Bright Future Academy",
                "bright@school.edu.gh",
                "0551234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        ReflectionTestUtils.setField(school, "id", 1L);

        when(schoolRepository.findById(1L))
                .thenReturn(Optional.of(school));

        // Act
        schoolService.deleteSchool(1L);

        // Verify
        verify(schoolRepository).findById(1L);
        verify(schoolRepository).delete(school);
    }

    @Test
    void deleteSchoolShouldThrowExceptionWhenNotFound() {

        // Arrange
        when(schoolRepository.findById(999L))
                .thenReturn(Optional.empty());

        // Act and Assert
        assertThrows(
                SchoolNotFoundException.class,
                () -> schoolService.deleteSchool(999L));

        // Verify
        verify(schoolRepository, never())
                .delete(any(School.class));
    }

    @Test
    void searchSchoolsShouldReturnMatchingSchools() {

        // Arrange
        School school = new School(
                "Bright Future Academy",
                "bright@school.edu.gh",
                "0551234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        Pageable pageable = PageRequest.of(0, 10);

        Page<School> schoolPage = new PageImpl<>(
                List.of(school),
                pageable,
                1);

        when(schoolRepository
                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        "Bright", "Bright", pageable))
                .thenReturn(schoolPage);

        // Act
        Page<School> result = schoolService.searchSchools(
                "Bright", pageable);

        // Assert
        assertFalse(result.isEmpty());
        assertEquals(1, result.getTotalElements());
        assertEquals(
                "Bright Future Academy",
                result.getContent().get(0).getName());

        // Verify
        verify(schoolRepository)
                .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        "Bright", "Bright", pageable);
    }

    @Test
    void registerSchoolShouldRejectEmailWithDifferentCapitalization() {

        when(schoolRepository.existsByEmailIgnoreCase("info@school.com"))
                .thenReturn(true);

        assertThrows(
                DuplicateSchoolEmailException.class,
                () -> schoolService.registerSchool(
                        "Another School",
                        "INFO@SCHOOL.COM",
                        "0201234567",
                        "East Legon",
                        "Greater Accra",
                        "Accra"));

        verify(schoolRepository, never()).saveAndFlush(any(School.class));
    }

    @Test
    void updateSchoolShouldRejectEmailWithDifferentCapitalization() {

        School existingSchool = new School(
                "Existing School",
                "existing@school.com",
                "0201234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        ReflectionTestUtils.setField(existingSchool, "id", 1L);

        when(schoolRepository.findById(1L))
                .thenReturn(Optional.of(existingSchool));

        when(schoolRepository.existsByEmailIgnoreCaseAndIdNot(
                "other@school.com", 1L))
                .thenReturn(true);

        assertThrows(
                DuplicateSchoolEmailException.class,
                () -> schoolService.updateSchool(
                        1L,
                        "Existing School",
                        "OTHER@SCHOOL.COM",
                        "0201234567",
                        "East Legon",
                        "Greater Accra",
                        "Accra"));

        verify(schoolRepository, never()).save(any(School.class));
    }

    @Test
    void registerSchoolShouldNormalizeEmailBeforeSaving() {

        when(schoolRepository.existsByEmailIgnoreCase("info@school.com"))
                .thenReturn(false);

        // Holds the same entity that saveAndFlush receives.
        java.util.concurrent.atomic.AtomicReference<School> savedSchool = new java.util.concurrent.atomic.AtomicReference<>();

        when(schoolRepository.saveAndFlush(any(School.class)))
                .thenAnswer(invocation -> {
                    School school = invocation.getArgument(0);

                    // Simulate the database-generated ID.
                    ReflectionTestUtils.setField(school, "id", 1L);
                    savedSchool.set(school);

                    return school;
                });

        when(schoolRepository.findById(1L))
                .thenAnswer(invocation -> Optional.ofNullable(savedSchool.get()));

        School result = schoolService.registerSchool(
                "Bright Future Academy",
                "  Info@School.com  ",
                "0201234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("info@school.com", result.getEmail());

        verify(schoolRepository).existsByEmailIgnoreCase("info@school.com");
        verify(schoolRepository).saveAndFlush(
                argThat(school -> school.getEmail().equals("info@school.com")));
        verify(schoolRepository).findById(1L);
    }

    @Test
    void updateSchoolShouldNormalizeEmailBeforeSaving() {

        School existingSchool = new School(
                "Bright Future Academy",
                "old@school.com",
                "0201234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        ReflectionTestUtils.setField(existingSchool, "id", 1L);

        when(schoolRepository.findById(1L))
                .thenReturn(Optional.of(existingSchool));

        when(schoolRepository.existsByEmailIgnoreCaseAndIdNot(
                "new@school.com", 1L))
                .thenReturn(false);

        when(schoolRepository.save(any(School.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        School result = schoolService.updateSchool(
                1L,
                "Bright Future Academy",
                "  New@School.com  ",
                "0201234567",
                "East Legon",
                "Greater Accra",
                "Accra");

        assertEquals("new@school.com", result.getEmail());

        verify(schoolRepository).save(
                argThat(school -> school.getEmail().equals("new@school.com")));
    }
}
