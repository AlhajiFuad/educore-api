package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.AcademicTerm;

public interface AcademicTermRepository
        extends JpaRepository<AcademicTerm, Long> {

    List<AcademicTerm> findAllByAcademicYear_IdOrderByStartDateAsc(
            Long academicYearId);

    Page<AcademicTerm> findAllByAcademicYear_Id(
            Long academicYearId, Pageable pageable);

    Optional<AcademicTerm> findByIdAndAcademicYear_Id(
            Long id, Long academicYearId);

    boolean existsByAcademicYear_IdAndNameIgnoreCase(
            Long academicYearId, String name);

boolean existsByAcademicYear_Id(Long academicYearId);
}