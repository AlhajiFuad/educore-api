package com.educore.educore_api.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import com.educore.educore_api.entity.School;
import com.educore.educore_api.enums.SchoolOnboardingStatus;

public interface SchoolRepository extends JpaRepository<School, Long> {

        boolean existsByEmailIgnoreCase(String email);

        boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

        Page<School> findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                        String name, String email, Pageable pageable);

        Page<School> findAllByOnboardingStatus(
                        SchoolOnboardingStatus onboardingStatus,
                        Pageable pageable);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                            SELECT school
                            FROM School school
                            WHERE school.id = :schoolId
                        """)
        Optional<School> findByIdForUpdate(
                        @Param("schoolId") Long schoolId);
}