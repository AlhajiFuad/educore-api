package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.educore.educore_api.entity.TeacherProfile;

import jakarta.persistence.LockModeType;

public interface TeacherProfileRepository
        extends JpaRepository<TeacherProfile, Long> {

    boolean existsByMembership_Id(Long membershipId);

    List<TeacherProfile> findAllByMembership_School_Id(Long schoolId);

    org.springframework.data.domain.Page<TeacherProfile> findAllByMembership_School_Id(
            Long schoolId, org.springframework.data.domain.Pageable pageable);

    Optional<TeacherProfile> findByIdAndMembership_School_Id(
            Long teacherId, Long schoolId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT teacher
            FROM TeacherProfile teacher
            WHERE teacher.id = :teacherId
              AND teacher.membership.school.id = :schoolId
            """)
    Optional<TeacherProfile> findByIdAndMembership_School_IdForUpdate(
            @Param("teacherId") Long teacherId,
            @Param("schoolId") Long schoolId);
}
