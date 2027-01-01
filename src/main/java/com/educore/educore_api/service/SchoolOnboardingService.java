package com.educore.educore_api.service;

import java.time.Instant;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.ApproveSchoolApplicationRequest;
import com.educore.educore_api.dto.SchoolOnboardingApplicationResponse;
import com.educore.educore_api.dto.SchoolOnboardingRequest;
import com.educore.educore_api.entity.School;
import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.entity.SchoolOnboardingApplication;
import com.educore.educore_api.entity.User;
import com.educore.educore_api.enums.MembershipStatus;
import com.educore.educore_api.enums.SchoolOnboardingStatus;
import com.educore.educore_api.enums.SchoolRole;
import com.educore.educore_api.repository.SchoolMembershipRepository;
import com.educore.educore_api.repository.SchoolOnboardingApplicationRepository;
import com.educore.educore_api.repository.SchoolRepository;
import com.educore.educore_api.repository.UserRepository;

@Service
public class SchoolOnboardingService {

    private final SchoolRepository schoolRepository;
    private final SchoolOnboardingApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;

    public SchoolOnboardingService(
            SchoolRepository schoolRepository,
            SchoolOnboardingApplicationRepository applicationRepository,
            UserRepository userRepository,
            SchoolMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder) {

        this.schoolRepository = schoolRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public SchoolOnboardingApplicationResponse submitApplication(
            SchoolOnboardingRequest request) {

        String schoolEmail = normalizeEmail(request.email());

        if (schoolRepository.existsByEmailIgnoreCase(schoolEmail)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A school with this email already exists."
            );
        }

        School school = new School(
            request.name().trim(),
            schoolEmail,
            request.phoneNumber(),
            request.address(),
            request.region(),
            request.town()
        );

        school.setOnboardingStatus(SchoolOnboardingStatus.PENDING);

        School savedSchool = schoolRepository.saveAndFlush(school);

        SchoolOnboardingApplication application =
            new SchoolOnboardingApplication();

        application.setSchool(savedSchool);
        application.setAdminFullName(request.adminFullName().trim());
        application.setAdminEmail(normalizeEmail(request.adminEmail()));

        SchoolOnboardingApplication savedApplication =
            applicationRepository.save(application);

        return new SchoolOnboardingApplicationResponse(savedApplication);
    }

    @Transactional(readOnly = true)
    public Page<SchoolOnboardingApplicationResponse> getApplications(
            SchoolOnboardingStatus status,
            Pageable pageable) {

        return applicationRepository
            .findAllBySchool_OnboardingStatus(status, pageable)
            .map(SchoolOnboardingApplicationResponse::new);
    }

    @Transactional
    public SchoolOnboardingApplicationResponse approveApplication(
            Long applicationId,
            Long reviewerId,
            ApproveSchoolApplicationRequest request) {

        SchoolOnboardingApplication application =
            applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Onboarding application not found."
                ));

        School school = schoolRepository.findByIdForUpdate(
                application.getSchool().getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "School not found."
            ));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.PENDING) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only pending applications can be approved."
            );
        }

        User reviewer = userRepository.findById(reviewerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Reviewing user was not found."
            ));

        String adminEmail = normalizeEmail(application.getAdminEmail());

        User administrator = userRepository
            .findByEmailIgnoreCase(adminEmail)
            .orElse(null);

        if (administrator == null) {
            String initialPassword = request == null
                ? null
                : request.initialPassword();

            if (initialPassword == null || initialPassword.isBlank()
                    || initialPassword.length() < 12) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An initial password of at least 12 characters is required for a new administrator."
                );
            }

            administrator = new User(
                application.getAdminFullName(),
                adminEmail,
                passwordEncoder.encode(initialPassword),
                null
            );

            administrator = userRepository.saveAndFlush(administrator);

        } else if (!administrator.isEnabled()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "The proposed administrator's account is disabled."
            );
        }

        if (membershipRepository.existsByUser_IdAndSchool_Id(
                administrator.getId(), school.getId())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This administrator already has a membership in this school."
            );
        }

        SchoolMembership membership = new SchoolMembership(
            administrator,
            school,
            SchoolRole.SCHOOL_ADMIN,
            MembershipStatus.ACTIVE
        );

        membershipRepository.save(membership);

        Instant now = Instant.now();

        school.setOnboardingStatus(SchoolOnboardingStatus.ACTIVE);
        school.setApprovedAt(now);
        school.setApprovedBy(reviewer);

        application.setReviewedAt(now);
        application.setReviewedBy(reviewer);
        application.setRejectionReason(null);

        schoolRepository.save(school);
        applicationRepository.save(application);

        return new SchoolOnboardingApplicationResponse(application);
    }

    @Transactional
    public SchoolOnboardingApplicationResponse rejectApplication(
            Long applicationId,
            Long reviewerId,
            String reason) {

        SchoolOnboardingApplication application =
            applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Onboarding application not found."
                ));

        School school = schoolRepository.findByIdForUpdate(
                application.getSchool().getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "School not found."
            ));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.PENDING) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Only pending applications can be rejected."
            );
        }

        User reviewer = userRepository.findById(reviewerId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Reviewing user was not found."
            ));

        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "A rejection reason is required."
            );
        }

        Instant now = Instant.now();

        school.setOnboardingStatus(SchoolOnboardingStatus.REJECTED);

        application.setReviewedAt(now);
        application.setReviewedBy(reviewer);
        application.setRejectionReason(reason.trim());

        schoolRepository.save(school);
        applicationRepository.save(application);

        return new SchoolOnboardingApplicationResponse(application);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}