package com.educore.educore_api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.educore.educore_api.entity.SchoolAnnouncement;

public interface SchoolAnnouncementRepository
        extends JpaRepository<SchoolAnnouncement, Long> {

    Optional<SchoolAnnouncement> findByIdAndSchool_Id(
            Long id, Long schoolId);

    List<SchoolAnnouncement> findAllBySchool_IdOrderByCreatedAtDesc(
            Long schoolId);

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