package com.educore.educore_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.ClassSubject;

public interface ClassSubjectRepository
        extends JpaRepository<ClassSubject, Long> {

    List<ClassSubject> findAllBySchoolClass_IdOrderBySubject_NameAsc(
        Long classId);

    boolean existsBySchoolClass_IdAndSubject_Id(
        Long classId, Long subjectId);

    Optional<ClassSubject> findByIdAndSchoolClass_Id(
        Long id, Long classId);

    void deleteByIdAndSchoolClass_Id(Long id, Long classId);
}