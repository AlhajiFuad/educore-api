package com.educore.educore_api.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.FeeStructure;

public interface FeeStructureRepository
        extends JpaRepository<FeeStructure, Long> {

    List<FeeStructure>
        findAllBySchool_IdOrderByCreatedAtDesc(Long schoolId);

    List<FeeStructure>
        findAllBySchoolClass_IdAndAcademicYear_IdOrderByCreatedAtDesc(
            Long classId, Long academicYearId);

    Page<FeeStructure> findAllBySchool_Id(
        Long schoolId, Pageable pageable);

    Page<FeeStructure> findAllBySchoolClass_IdAndAcademicYear_Id(
        Long classId, Long academicYearId, Pageable pageable);

    Optional<FeeStructure> findByIdAndSchool_Id(
        Long id, Long schoolId);

    boolean existsBySchoolClass_IdAndAcademicYear_IdAndNameIgnoreCase(
        Long classId, Long academicYearId, String name);

    boolean existsBySchoolClass_IdAndAcademicYear_IdAndNameIgnoreCaseAndIdNot(
        Long classId, Long academicYearId, String name, Long id);

boolean existsByAcademicYear_Id(Long academicYearId);

boolean existsBySchoolClass_Id(Long classId);
}