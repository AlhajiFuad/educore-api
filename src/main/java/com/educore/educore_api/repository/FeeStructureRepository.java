package com.educore.educore_api.repository;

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

    Optional<FeeStructure> findByIdAndSchool_Id(
        Long id, Long schoolId);

    boolean existsBySchoolClass_IdAndAcademicYear_IdAndNameIgnoreCase(
        Long classId, Long academicYearId, String name);

    boolean existsBySchoolClass_IdAndAcademicYear_IdAndNameIgnoreCaseAndIdNot(
        Long classId, Long academicYearId, String name, Long id);
}