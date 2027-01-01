package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.ClassSubject;

public interface ClassSubjectRepository
        extends JpaRepository<ClassSubject, Long> {

    List<ClassSubject> findAllBySchoolClass_IdOrderBySubject_NameAsc(
        Long classId);

    Page<ClassSubject> findAllBySchoolClass_Id(
        Long classId, Pageable pageable);

    boolean existsBySchoolClass_IdAndSubject_Id(
        Long classId, Long subjectId);

    Optional<ClassSubject> findByIdAndSchoolClass_Id(
        Long id, Long classId);

    void deleteByIdAndSchoolClass_Id(Long id, Long classId);

boolean existsBySubject_Id(Long subjectId);

boolean existsBySchoolClass_Id(Long classId);
}