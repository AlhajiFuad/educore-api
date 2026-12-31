package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.Subject;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findAllBySchool_IdOrderByNameAsc(Long schoolId);

    Page<Subject> findAllBySchool_Id(Long schoolId, Pageable pageable);

    Optional<Subject> findByIdAndSchool_Id(Long id, Long schoolId);

    boolean existsBySchool_IdAndCodeIgnoreCase(Long schoolId, String code);

    boolean existsBySchool_IdAndNameIgnoreCase(Long schoolId, String name);

    boolean existsBySchool_IdAndCodeIgnoreCaseAndIdNot(
        Long schoolId, String code, Long id);

    boolean existsBySchool_IdAndNameIgnoreCaseAndIdNot(
        Long schoolId, String name, Long id);
}