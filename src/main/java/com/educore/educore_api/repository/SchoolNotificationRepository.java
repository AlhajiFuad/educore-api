package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.SchoolNotification;

public interface SchoolNotificationRepository
        extends JpaRepository<SchoolNotification, Long> {

    List<SchoolNotification>
        findAllBySchool_IdAndRecipientMembership_IdOrderByCreatedAtDesc(
            Long schoolId, Long membershipId);

    Page<SchoolNotification>
        findAllBySchool_IdAndRecipientMembership_Id(
            Long schoolId, Long membershipId, Pageable pageable);

    List<SchoolNotification>
        findAllBySchool_IdAndRecipientMembership_IdAndReadFalseOrderByCreatedAtDesc(
            Long schoolId, Long membershipId);

    Page<SchoolNotification>
        findAllBySchool_IdAndRecipientMembership_IdAndReadFalse(
            Long schoolId, Long membershipId, Pageable pageable);

    Optional<SchoolNotification> findByIdAndSchool_IdAndRecipientMembership_Id(
        Long id, Long schoolId, Long membershipId);

    long countBySchool_IdAndRecipientMembership_IdAndReadFalse(
        Long schoolId, Long membershipId);

    boolean existsBySchool_IdAndRecipientMembership_IdAndTypeAndRelatedEntityId(
        Long schoolId,
        Long recipientMembershipId,
        com.educore.educore_api.enums.NotificationType type,
        Long relatedEntityId);
}
