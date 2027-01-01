package com.educore.educore_api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.educore.educore_api.entity.SchoolAnnouncement;

public interface SchoolAnnouncementRepository
        extends JpaRepository<SchoolAnnouncement, Long> {

    Optional<SchoolAnnouncement> findByIdAndSchool_Id(
            Long id, Long schoolId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT announcement
            FROM SchoolAnnouncement announcement
            WHERE announcement.id = :announcementId
              AND announcement.school.id = :schoolId
            """)
    Optional<SchoolAnnouncement> findByIdAndSchool_IdForUpdate(
            @Param("announcementId") Long announcementId,
            @Param("schoolId") Long schoolId);

    List<SchoolAnnouncement> findAllBySchool_IdOrderByCreatedAtDesc(
            Long schoolId);

    Page<SchoolAnnouncement> findAllBySchool_Id(
            Long schoolId, Pageable pageable);

    @Query("""
        SELECT a FROM SchoolAnnouncement a
        WHERE a.school.id = :schoolId
          AND a.published = true
          AND a.publishAt <= :now
          AND (a.expiresAt IS NULL OR a.expiresAt >= :now)
        """)
    Page<SchoolAnnouncement> findVisibleAnnouncements(
            @Param("schoolId") Long schoolId,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    List<SchoolAnnouncement>
    findAllBySchool_IdAndPublishedTrueAndPublishAtLessThanEqualAndExpiresAtIsNullOrderByCreatedAtDesc(
            Long schoolId, LocalDateTime now);

    List<SchoolAnnouncement>
    findAllBySchool_IdAndPublishedTrueAndPublishAtLessThanEqualAndExpiresAtGreaterThanEqualOrderByCreatedAtDesc(
            Long schoolId, LocalDateTime now, LocalDateTime expiryCheck);
    @Query("""
        SELECT a FROM SchoolAnnouncement a
        WHERE a.published = true
          AND (a.publishAt IS NULL OR a.publishAt <= :now)
          AND (a.expiresAt IS NULL OR a.expiresAt >= :now)
        """)
    List<SchoolAnnouncement> findAllDueForNotification(
        @Param("now") LocalDateTime now);

}