package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.SchoolClass;

public interface SchoolClassRepository
                extends JpaRepository<SchoolClass, Long> {

        List<SchoolClass> findAllBySchool_IdAndAcademicYear_IdOrderByLevelAscNameAsc(
                        Long schoolId, Long academicYearId);

        Optional<SchoolClass> findByIdAndSchool_Id(
                        Long id, Long schoolId);

        boolean existsByAcademicYear_IdAndNameIgnoreCaseAndStreamIgnoreCase(
                        Long academicYearId, String name, String stream);

        List<SchoolClass> findAllBySchool_IdOrderByLevelAscNameAsc(Long schoolId);
}