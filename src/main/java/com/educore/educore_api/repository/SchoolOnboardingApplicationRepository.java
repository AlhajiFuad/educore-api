package com.educore.educore_api.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.educore.educore_api.entity.SchoolOnboardingApplication;

import jakarta.persistence.LockModeType;

public interface SchoolOnboardingApplicationRepository
        extends JpaRepository<SchoolOnboardingApplication, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT application
            FROM SchoolOnboardingApplication application
            JOIN FETCH application.school
            WHERE application.id = :id
            """)
    Optional<SchoolOnboardingApplication> findByIdForUpdate(
            @Param("id") Long id);

    Page<SchoolOnboardingApplication> findAllBySchool_OnboardingStatus(
            com.educore.educore_api.enums.SchoolOnboardingStatus status,
            Pageable pageable);

    Optional<SchoolOnboardingApplication> findBySchool_Id(Long schoolId);
}