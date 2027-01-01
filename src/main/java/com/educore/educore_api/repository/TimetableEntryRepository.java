
package com.educore.educore_api.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.educore.educore_api.entity.TimetableEntry;

public interface TimetableEntryRepository
        extends JpaRepository<TimetableEntry, Long> {

    List<TimetableEntry> findAllBySchoolClass_IdOrderByDayOfWeekAscStartTimeAsc(
        Long classId);

    Page<TimetableEntry> findAllBySchoolClass_Id(
        Long classId, Pageable pageable);

    Optional<TimetableEntry> findByIdAndSchoolClass_Id(
        Long id, Long classId);

    @Query("""
        SELECT COUNT(t) > 0 FROM TimetableEntry t
        WHERE t.schoolClass.id = :classId
        AND t.dayOfWeek = :day
        AND t.startTime < :endTime
        AND t.endTime > :startTime
        AND (:excludeId IS NULL OR t.id <> :excludeId)
        """)
    boolean hasClassConflict(
        @Param("classId") Long classId,
        @Param("day") DayOfWeek day,
        @Param("startTime") LocalTime startTime,
        @Param("endTime") LocalTime endTime,
        @Param("excludeId") Long excludeId);

    @Query("""
        SELECT COUNT(t) > 0 FROM TimetableEntry t
        WHERE t.teacher.id = :teacherId
        AND t.dayOfWeek = :day
        AND t.startTime < :endTime
        AND t.endTime > :startTime
        AND (:excludeId IS NULL OR t.id <> :excludeId)
        """)
    boolean hasTeacherConflict(
        @Param("teacherId") Long teacherId,
        @Param("day") DayOfWeek day,
        @Param("startTime") LocalTime startTime,
        @Param("endTime") LocalTime endTime,
        @Param("excludeId") Long excludeId);

    @Query("""
        SELECT COUNT(t) > 0 FROM TimetableEntry t
        WHERE t.schoolClass.school.id = :schoolId
        AND LOWER(t.room) = LOWER(:room)
        AND t.dayOfWeek = :day
        AND t.startTime < :endTime
        AND t.endTime > :startTime
        AND (:excludeId IS NULL OR t.id <> :excludeId)
        """)
    boolean hasRoomConflict(
        @Param("schoolId") Long schoolId,
        @Param("room") String room,
        @Param("day") DayOfWeek day,
        @Param("startTime") LocalTime startTime,
        @Param("endTime") LocalTime endTime,
        @Param("excludeId") Long excludeId);

boolean existsByClassSubject_Id(Long classSubjectId);
}
