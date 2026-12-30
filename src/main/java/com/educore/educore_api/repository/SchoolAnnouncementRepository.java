package com.educore.educore_api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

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
}