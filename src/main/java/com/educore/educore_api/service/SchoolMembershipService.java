package com.educore.educore_api.service;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import com.educore.educore_api.dto.InvitationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.CreateMembershipRequest;
import com.educore.educore_api.dto.InvitationResponse;
import com.educore.educore_api.dto.MembershipResponse;
import com.educore.educore_api.dto.UpdateMembershipRequest;
import com.educore.educore_api.entity.School;
import com.educore.educore_api.entity.SchoolMembership;
import com.educore.educore_api.entity.User;
import com.educore.educore_api.enums.MembershipStatus;
import com.educore.educore_api.enums.SchoolOnboardingStatus;
import com.educore.educore_api.enums.SchoolRole;
import com.educore.educore_api.repository.SchoolMembershipRepository;
import com.educore.educore_api.repository.SchoolRepository;
import com.educore.educore_api.repository.UserRepository;

@Service
public class SchoolMembershipService {

        private final SchoolMembershipRepository membershipRepository;
        private final SchoolRepository schoolRepository;
        private final UserRepository userRepository;

        public SchoolMembershipService(
                        SchoolMembershipRepository membershipRepository,
                        SchoolRepository schoolRepository,
                        UserRepository userRepository) {

                this.membershipRepository = membershipRepository;
                this.schoolRepository = schoolRepository;
                this.userRepository = userRepository;
        }

        @Transactional(readOnly = true)
        public Page<MembershipResponse> getMembershipsPage(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        int page,
                        int size) {

                School school = getActiveSchool(schoolId);

                authorizeSchoolManagement(
                                requesterId,
                                school.getId(),
                                platformAdmin);

                validatePage(page, size);

                Pageable pageable = PageRequest.of(
                                page,
                                Math.min(size, 100),
                                Sort.by(Sort.Direction.DESC, "createdAt")
                                                .and(Sort.by(Sort.Direction.DESC, "id")));

                return membershipRepository.findAllBySchool_Id(schoolId, pageable)
                                .map(MembershipResponse::new);
        }

        private void validatePage(int page, int size) {
                if (page < 0 || size < 1) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Page must be zero or greater and size must be positive.");
                }
        }

        @Transactional(readOnly = true)
        public List<MembershipResponse> getMemberships(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin) {

                School school = getActiveSchool(schoolId);

                authorizeSchoolManagement(
                                requesterId,
                                school.getId(),
                                platformAdmin);

                return membershipRepository.findAllBySchool_Id(schoolId)
                                .stream()
                                .map(MembershipResponse::new)
                                .toList();
        }

        @Transactional
        public MembershipResponse addMembership(
                        Long schoolId,
                        Long requesterId,
                        boolean platformAdmin,
                        CreateMembershipRequest request) {

                School school = getActiveSchoolForUpdate(schoolId);

                authorizeSchoolManagement(
                                requesterId,
                                school.getId(),
                                platformAdmin);

                String email = request.email()
                                .trim()
                                .toLowerCase(Locale.ROOT);

                User user = userRepository.findByEmailIgnoreCase(email)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "No user account exists with this email address."));

                if (!user.isEnabled()) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "A disabled user cannot be added to a school.");
                }

                if (membershipRepository.existsByUser_IdAndSchool_Id(
                                user.getId(), schoolId)) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "This user already has a membership in this school.");
                }

                SchoolMembership membership = new SchoolMembership(
                                user,
                                school,
                                request.role(),
                                MembershipStatus.INVITED);

                return new MembershipResponse(
                                membershipRepository.save(membership));
        }

        @Transactional
        public MembershipResponse acceptInvitation(
                        Long schoolId,
                        Long membershipId,
                        Long requesterId) {

                getActiveSchoolForUpdate(schoolId);

                SchoolMembership membership = membershipRepository
                                .findByIdAndSchoolIdForUpdate(membershipId, schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Invitation not found."));

                // An invitation can only be accepted by its intended user.
                if (!membership.getUser().getId().equals(requesterId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Invitation not found.");
                }

                if (!membership.getUser().isEnabled()) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "A disabled user cannot accept an invitation.");
                }

                if (membership.getStatus() != MembershipStatus.INVITED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "This invitation is no longer available for acceptance.");
                }

                membership.setStatus(MembershipStatus.ACTIVE);

                return new MembershipResponse(
                                membershipRepository.save(membership));
        }

        @Transactional
        public MembershipResponse declineInvitation(
                        Long schoolId,
                        Long membershipId,
                        Long requesterId) {

                getActiveSchoolForUpdate(schoolId);

                SchoolMembership membership = membershipRepository
                                .findByIdAndSchoolIdForUpdate(membershipId, schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Invitation not found."));

                if (!membership.getUser().getId().equals(requesterId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Invitation not found.");
                }

                if (membership.getStatus() != MembershipStatus.INVITED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "This invitation is no longer available for decline.");
                }

                membership.setStatus(MembershipStatus.DECLINED);

                return new MembershipResponse(
                                membershipRepository.save(membership));
        }

        @Transactional
        public MembershipResponse updateMembership(
                        Long schoolId,
                        Long membershipId,
                        Long requesterId,
                        boolean platformAdmin,
                        UpdateMembershipRequest request) {

                School school = getActiveSchoolForUpdate(schoolId);

                authorizeSchoolManagement(
                                requesterId,
                                school.getId(),
                                platformAdmin);

                List<SchoolMembership> lockedMemberships = membershipRepository.findAllBySchoolIdForUpdate(schoolId);

                SchoolMembership membership = lockedMemberships.stream()
                                .filter(item -> item.getId().equals(membershipId))
                                .findFirst()
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Membership not found in this school."));

                ensureAdministratorRemains(
                                lockedMemberships,
                                membership,
                                request.role(),
                                request.status());

                membership.setRole(request.role());
                membership.setStatus(request.status());

                return new MembershipResponse(
                                membershipRepository.save(membership));
        }

        @Transactional
        public void removeMembership(
                        Long schoolId,
                        Long membershipId,
                        Long requesterId,
                        boolean platformAdmin) {

                School school = getActiveSchoolForUpdate(schoolId);

                authorizeSchoolManagement(
                                requesterId,
                                school.getId(),
                                platformAdmin);

                List<SchoolMembership> lockedMemberships = membershipRepository.findAllBySchoolIdForUpdate(schoolId);

                SchoolMembership membership = lockedMemberships.stream()
                                .filter(item -> item.getId().equals(membershipId))
                                .findFirst()
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Membership not found in this school."));

                ensureAdministratorRemains(
                                lockedMemberships,
                                membership,
                                null,
                                null);

                membershipRepository.delete(membership);
        }

        @Transactional(readOnly = true)
        public List<InvitationResponse> getMyInvitations(Long userId) {

                return membershipRepository
                                .findAllByUser_IdAndStatusOrderByCreatedAtDesc(
                                                userId,
                                                MembershipStatus.INVITED)
                                .stream()
                                .map(InvitationResponse::new)
                                .toList();
        }

        @Transactional(readOnly = true)
        public Page<InvitationResponse> getMyInvitationsPage(
                        Long userId,
                        int page,
                        int size) {

                validatePage(page, size);

                Pageable pageable = PageRequest.of(
                                page,
                                Math.min(size, 100),
                                Sort.by(Sort.Direction.DESC, "createdAt")
                                                .and(Sort.by(Sort.Direction.DESC, "id")));

                return membershipRepository
                                .findAllByUser_IdAndStatus(
                                                userId,
                                                MembershipStatus.INVITED,
                                                pageable)
                                .map(InvitationResponse::new);
        }

        private School getActiveSchool(Long schoolId) {

                School school = schoolRepository.findById(schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "School not found."));

                if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Memberships cannot be managed for an inactive school.");
                }

                return school;
        }

        private School getActiveSchoolForUpdate(Long schoolId) {

                School school = schoolRepository.findByIdForUpdate(schoolId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "School not found."));

                if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Memberships cannot be managed for an inactive school.");
                }

                return school;
        }

        private void authorizeSchoolManagement(
                        Long requesterId,
                        Long schoolId,
                        boolean platformAdmin) {

                if (platformAdmin) {
                        return;
                }

                SchoolMembership requesterMembership = membershipRepository.findByUser_IdAndSchool_Id(
                                requesterId,
                                schoolId).orElseThrow(
                                                () -> new ResponseStatusException(
                                                                HttpStatus.FORBIDDEN,
                                                                "You do not belong to this school."));

                if (requesterMembership.getStatus() != MembershipStatus.ACTIVE
                                || requesterMembership.getRole() != SchoolRole.SCHOOL_ADMIN) {

                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Only active school administrators can manage memberships.");
                }
        }

        private void ensureAdministratorRemains(
                        List<SchoolMembership> memberships,
                        SchoolMembership target,
                        SchoolRole newRole,
                        MembershipStatus newStatus) {

                boolean targetIsActiveAdministrator = target.getRole() == SchoolRole.SCHOOL_ADMIN
                                && target.getStatus() == MembershipStatus.ACTIVE;

                if (!targetIsActiveAdministrator) {
                        return;
                }

                boolean targetRemainsAdministrator = newRole == SchoolRole.SCHOOL_ADMIN
                                && newStatus == MembershipStatus.ACTIVE;

                if (targetRemainsAdministrator) {
                        return;
                }

                long otherActiveAdministrators = memberships.stream()
                                .filter(item -> !item.getId().equals(target.getId()))
                                .filter(item -> item.getRole() == SchoolRole.SCHOOL_ADMIN)
                                .filter(item -> item.getStatus() == MembershipStatus.ACTIVE)
                                .count();

                if (otherActiveAdministrators == 0) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "The last active school administrator cannot be demoted, suspended or removed.");
                }
        }
}