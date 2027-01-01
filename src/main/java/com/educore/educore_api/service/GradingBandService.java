
package com.educore.educore_api.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class GradingBandService {

    private final GradingBandRepository repository;
    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;

    public GradingBandService(
            GradingBandRepository repository,
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository) {
        this.repository = repository;
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional
    public GradingBandResponse create(
            Long schoolId, Long requesterId,
            boolean platformAdmin, GradingBandRequest request) {

        School school = getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        lockSchool(schoolId);
        validateRange(request);

        if (repository.existsBySchool_IdAndGradeIgnoreCase(
                schoolId, request.grade().trim())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This grade already exists.");
        }

        if (repository
                .existsBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqual(
                    schoolId, request.maximumPercentage(),
                    request.minimumPercentage())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Grading percentage ranges cannot overlap.");
        }

        GradingBand band = new GradingBand(
            school, request.grade().trim(),
            request.minimumPercentage(),
            request.maximumPercentage(),
            request.remark().trim());

        return new GradingBandResponse(repository.save(band));
    }

    @Transactional(readOnly = true)
    public List<GradingBandResponse> getAll(Long schoolId) {
        getSchool(schoolId);

        return repository
            .findAllBySchool_IdOrderByMinimumPercentageDesc(schoolId)
            .stream().map(GradingBandResponse::new).toList();
    }

    @Transactional
    public GradingBandResponse update(
            Long schoolId, Long bandId, Long requesterId,
            boolean platformAdmin, GradingBandRequest request) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        lockSchool(schoolId);
        validateRange(request);

        GradingBand band = repository.findByIdAndSchool_Id(bandId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Grading band not found."));

        if (repository.existsBySchool_IdAndGradeIgnoreCaseAndIdNot(
                schoolId, request.grade().trim(), bandId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This grade already exists.");
        }

        if (repository
                .existsBySchool_IdAndMinimumPercentageLessThanEqualAndMaximumPercentageGreaterThanEqualAndIdNot(
                    schoolId, request.maximumPercentage(),
                    request.minimumPercentage(), bandId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Grading percentage ranges cannot overlap.");
        }

        band.update(
            request.grade().trim(),
            request.minimumPercentage(),
            request.maximumPercentage(),
            request.remark().trim());

        return new GradingBandResponse(repository.save(band));
    }

    @Transactional
    public void delete(
            Long schoolId, Long bandId, Long requesterId,
            boolean platformAdmin) {

        getSchool(schoolId);
        authorize(schoolId, requesterId, platformAdmin);

        lockSchool(schoolId);

        GradingBand band = repository.findByIdAndSchool_Id(bandId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Grading band not found."));

        repository.delete(band);
    }

    private void validateRange(GradingBandRequest request) {
        if (request.minimumPercentage()
                .compareTo(request.maximumPercentage()) > 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Minimum percentage cannot exceed maximum percentage.");
        }
    }

    private School lockSchool(Long schoolId) {
        School school = schoolRepository.findByIdForUpdate(schoolId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "This school is not active.");
        }

        return school;
    }

    private School getSchool(Long schoolId) {
        School school = schoolRepository.findById(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This school is not active.");
        }

        return school;
    }

    private void authorize(
            Long schoolId, Long requesterId, boolean platformAdmin) {
        if (platformAdmin) return;

        SchoolMembership membership = membershipRepository
            .findByUser_IdAndSchool_Id(requesterId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only active school administrators can manage grading bands.");
        }
    }
}
