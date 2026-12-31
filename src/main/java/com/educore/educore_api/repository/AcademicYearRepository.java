package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.AcademicYear;

public interface AcademicYearRepository
                extends JpaRepository<AcademicYear, Long> {

        List<AcademicYear> findAllBySchool_IdOrderByStartDateDesc(Long schoolId);

        Page<AcademicYear> findAllBySchool_Id(Long schoolId, Pageable pageable);

        Optional<AcademicYear> findByIdAndSchool_Id(Long id, Long schoolId);

        boolean existsBySchool_IdAndNameIgnoreCase(Long schoolId, String name);

        boolean existsBySchool_IdAndNameIgnoreCaseAndIdNot(
                        Long schoolId, String name, Long id);

        Optional<AcademicYear> findFirstBySchool_IdAndActiveTrue(Long schoolId);
}