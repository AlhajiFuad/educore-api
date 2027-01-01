package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import com.educore.educore_api.entity.StudentProfile;

public interface StudentProfileRepository
        extends JpaRepository<StudentProfile, Long> {

    boolean existsByMembership_Id(Long membershipId);

    boolean existsBySchool_IdAndAdmissionNumberIgnoreCaseAndIdNot(
            Long schoolId, String admissionNumber, Long id);

    List<StudentProfile> findAllBySchool_IdOrderByAdmissionNumberAsc(Long schoolId);

    Page<StudentProfile> findAllBySchool_Id(Long schoolId, Pageable pageable);

    Optional<StudentProfile> findByIdAndSchool_Id(Long id, Long schoolId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT student
            FROM StudentProfile student
            WHERE student.id = :studentId
              AND student.school.id = :schoolId
            """)
    Optional<StudentProfile> findByIdAndSchool_IdForUpdate(
            @Param("studentId") Long studentId,
            @Param("schoolId") Long schoolId);
    Optional<StudentProfile> findByMembership_User_IdAndSchool_Id(
            Long userId, Long schoolId);

}
