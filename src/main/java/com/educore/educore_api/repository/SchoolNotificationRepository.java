package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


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

    @Modifying(flushAutomatically = true)
    @Query(value = """
        INSERT INTO school_notifications (
            school_id,
            recipient_membership_id,
            student_id,
            type,
            title,
            message,
            related_entity_id
        )
        VALUES (
            :schoolId,
            :recipientMembershipId,
            :studentId,
            :type,
            :title,
            :message,
            :relatedEntityId
        )
        ON CONFLICT (
            school_id,
            recipient_membership_id,
            type,
            related_entity_id
        )
        WHERE type IN ('ANNOUNCEMENT', 'FEE_REMINDER')
          AND related_entity_id IS NOT NULL
        DO NOTHING
        """, nativeQuery = true)
    int insertDispatchNotification(
        @Param("schoolId") Long schoolId,
        @Param("recipientMembershipId") Long recipientMembershipId,
        @Param("studentId") Long studentId,
        @Param("type") String type,
        @Param("title") String title,
        @Param("message") String message,
        @Param("relatedEntityId") Long relatedEntityId);
}
