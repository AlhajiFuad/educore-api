package com.educore.educore_api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.SchoolCalendarEvent;
import com.educore.educore_api.enums.CalendarEventType;

public interface SchoolCalendarEventRepository
        extends JpaRepository<SchoolCalendarEvent, Long> {

    Optional<SchoolCalendarEvent> findByIdAndSchool_Id(
            Long id, Long schoolId);

    List<SchoolCalendarEvent>
    findAllBySchool_IdAndStartAtLessThanEqualAndEndAtGreaterThanEqualOrderByStartAtAsc(
            Long schoolId, LocalDateTime end, LocalDateTime start);

    List<SchoolCalendarEvent>
    findAllBySchool_IdAndPublishedTrueAndStartAtLessThanEqualAndEndAtGreaterThanEqualOrderByStartAtAsc(
            Long schoolId, LocalDateTime end, LocalDateTime start);

    List<SchoolCalendarEvent>
    findAllBySchool_IdAndEventTypeAndStartAtLessThanEqualAndEndAtGreaterThanEqualOrderByStartAtAsc(
            Long schoolId, CalendarEventType eventType,
            LocalDateTime end, LocalDateTime start);
}