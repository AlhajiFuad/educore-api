package com.educore.educore_api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.StudentReportCardSubject;

public interface StudentReportCardSubjectRepository
        extends JpaRepository<StudentReportCardSubject, Long> {

    List<StudentReportCardSubject>
    findAllByReportCard_IdOrderBySubjectNameSnapshotAsc(Long reportCardId);

    void deleteAllByReportCard_Id(Long reportCardId);

boolean existsBySubject_Id(Long subjectId);
}
