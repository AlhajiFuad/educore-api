
package com.educore.educore_api.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.educore.educore_api.entity.TimetableEntry;

public record TimetableEntryResponse(
    Long id,
    Long classId,
    String className,
    Long classSubjectId,
    Long subjectId,
    String subjectCode,
    String subjectName,
    Long teacherId,
    String teacherName,
    DayOfWeek dayOfWeek,
    LocalTime startTime,
    LocalTime endTime,
    String room
) {
    public TimetableEntryResponse(TimetableEntry entry) {
        this(
            entry.getId(),
            entry.getSchoolClass().getId(),
            entry.getSchoolClass().getName(),
            entry.getClassSubject().getId(),
            entry.getClassSubject().getSubject().getId(),
            entry.getClassSubject().getSubject().getCode(),
            entry.getClassSubject().getSubject().getName(),
            entry.getTeacher() == null ? null : entry.getTeacher().getId(),
            entry.getTeacher() == null ? null :
                entry.getTeacher().getMembership().getUser().getFullName(),
            entry.getDayOfWeek(),
            entry.getStartTime(),
            entry.getEndTime(),
            entry.getRoom()
        );
    }
}
