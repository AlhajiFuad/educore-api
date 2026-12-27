package com.educore.educore_api.dto;

import com.educore.educore_api.entity.SchoolClass;

public record SchoolClassResponse(
        Long id,
        Long schoolId,
        Long academicYearId,
        String academicYearName,
        String name,
        String level,
        String stream,
        Long teacherId,
        String teacherName
) {
    public SchoolClassResponse(SchoolClass schoolClass) {
        this(
                schoolClass.getId(),
                schoolClass.getSchool().getId(),
                schoolClass.getAcademicYear().getId(),
                schoolClass.getAcademicYear().getName(),
                schoolClass.getName(),
                schoolClass.getLevel(),
                schoolClass.getStream(),
                schoolClass.getClassTeacher() == null
                        ? null : schoolClass.getClassTeacher().getId(),
                schoolClass.getClassTeacher() == null
                        ? null
                        : schoolClass.getClassTeacher().getMembership()
                                .getUser().getFullName()
        );
    }
}