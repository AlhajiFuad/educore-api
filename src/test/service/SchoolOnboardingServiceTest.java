package com.educore.educore_api.service;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.SchoolOnboardingRequest;
import com.educore.educore_api.entity.School;
import com.educore.educore_api.entity.SchoolOnboardingApplication;
import com.educore.educore_api.entity.User;
import com.educore.educore_api.enums.SchoolOnboardingStatus;
import com.educore.educore_api.repository.SchoolMembershipRepository;
import com.educore.educore_api.repository.SchoolOnboardingApplicationRepository;
import com.educore.educore_api.repository.SchoolRepository;
import com.educore.educore_api.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchoolOnboardingServiceTest {

    @Mock
    private SchoolRepository schoolRepository;

    @Mock
    private SchoolOnboardingApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SchoolMembershipRepository membershipRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private SchoolOnboardingService onboardingService;

    @Test
    void submitApplicationShouldCreatePendingSchool() {

        SchoolOnboardingRequest request = new SchoolOnboardingRequest(
            "Bright Future Academy",
            " INFO@BRIGHTFUTURE.EDU.GH ",
            "0551234567",
            "East Legon",
            "Greater Accra",
            "Accra",
            "John Mensah",
            "JOHN@EXAMPLE.COM"
        );

        when(schoolRepository.existsByEmailIgnoreCase(any()))
            .thenReturn(false);

        when(schoolRepository.saveAndFlush(any(School.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        when(applicationRepository.save(
                any(SchoolOnboardingApplication.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        var response = onboardingService.submitApplication(request);

        ArgumentCaptor<School> schoolCaptor =
            ArgumentCaptor.forClass(School.class);

        verify(schoolRepository).saveAndFlush(schoolCaptor.capture());

        School savedSchool = schoolCaptor.getValue();

        assertEquals("info@brightfuture.edu.gh", savedSchool.getEmail());
        assertEquals(
            SchoolOnboardingStatus.PENDING,
            savedSchool.getOnboardingStatus()
        );

        assertEquals("john@example.com", response.adminEmail());
        assertEquals("John Mensah", response.adminFullName());

        verify(applicationRepository).save(
            any(SchoolOnboardingApplication.class)
        );
    }

    @Test
    void submitApplicationShouldRejectDuplicateSchoolEmail() {

        SchoolOnboardingRequest request = new SchoolOnboardingRequest(
            "Bright Future Academy",
            "info@brightfuture.edu.gh",
            "0551234567",
            "East Legon",
            "Greater Accra",
            "Accra",
            "John Mensah",
            "john@example.com"
        );

        when(schoolRepository.existsByEmailIgnoreCase(any()))
            .thenReturn(true);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> onboardingService.submitApplication(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(schoolRepository, never()).saveAndFlush(any());
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void approveApplicationShouldRejectNonPendingApplication() {

        SchoolOnboardingApplication application =
            mock(SchoolOnboardingApplication.class);

        School school = mock(School.class);

        when(applicationRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(application));

        when(application.getSchool()).thenReturn(school);

        when(school.getOnboardingStatus())
            .thenReturn(SchoolOnboardingStatus.ACTIVE);

        ResponseStatusException exception = assertThrows(
            ResponseStatusException.class,
            () -> onboardingService.approveApplication(1L, 10L, null)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verifyNoInteractions(userRepository);
        verify(membershipRepository, never()).save(any());
    }
}