

package com.educore.educore_api.service;

import java.time.LocalTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.*;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class TimetableService {

    private final TimetableEntryRepository timetableRepository;
    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final SchoolClassRepository classRepository;
    private final ClassSubjectRepository classSubjectRepository;
    private final TeacherProfileRepository teacherRepository;

    public TimetableService(
            TimetableEntryRepository timetableRepository,
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            SchoolClassRepository classRepository,
            ClassSubjectRepository classSubjectRepository,
            TeacherProfileRepository teacherRepository) {
        this.timetableRepository = timetableRepository;
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.classRepository = classRepository;
        this.classSubjectRepository = classSubjectRepository;
        this.teacherRepository = teacherRepository;
    }

    @Transactional
    public TimetableEntryResponse create(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin, CreateTimetableEntryRequest request) {

        lockSchool(schoolId);
        SchoolClass schoolClass = getAuthorizedClass(
            schoolId, classId, requesterId, platformAdmin);

        validateTimes(request.startTime(), request.endTime());

        ClassSubject assignment = getClassSubject(
            classId, request.classSubjectId());

        TeacherProfile teacher = getTeacher(schoolId, request.teacherId());

        validateConflicts(
            schoolId, classId, teacher, request.dayOfWeek(),
            request.startTime(), request.endTime(), request.room(), null);

        TimetableEntry entry = new TimetableEntry(
            schoolClass, assignment, teacher, request.dayOfWeek(),
            request.startTime(), request.endTime(), normalizeRoom(request.room()));

        return new TimetableEntryResponse(timetableRepository.save(entry));
    }

    @Transactional(readOnly = true)
    public List<TimetableEntryResponse> getAll(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin) {

        getAuthorizedClass(schoolId, classId, requesterId, platformAdmin);

        return timetableRepository
            .findAllBySchoolClass_IdOrderByDayOfWeekAscStartTimeAsc(classId)
            .stream().map(TimetableEntryResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<TimetableEntryResponse> getAllPage(
            Long schoolId,
            Long classId,
            Long requesterId,
            boolean platformAdmin,
            int page,
            int size) {

        getAuthorizedClass(schoolId, classId, requesterId, platformAdmin);

        if (page < 0 || size < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be zero or greater and size must be positive.");
        }

        Pageable pageable = PageRequest.of(
                page,
                Math.min(size, 100),
                Sort.by(Sort.Direction.ASC, "dayOfWeek")
                        .and(Sort.by(Sort.Direction.ASC, "startTime"))
                        .and(Sort.by(Sort.Direction.ASC, "id")));

        return timetableRepository
                .findAllBySchoolClass_Id(classId, pageable)
                .map(TimetableEntryResponse::new);
    }

    @Transactional
    public TimetableEntryResponse update(
            Long schoolId, Long classId, Long entryId, Long requesterId,
            boolean platformAdmin, UpdateTimetableEntryRequest request) {

        lockSchool(schoolId);
        getAuthorizedClass(schoolId, classId, requesterId, platformAdmin);

        TimetableEntry entry = timetableRepository
            .findByIdAndSchoolClass_Id(entryId, classId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Timetable entry not found."));

        validateTimes(request.startTime(), request.endTime());

        ClassSubject assignment = getClassSubject(
            classId, request.classSubjectId());

        TeacherProfile teacher = getTeacher(schoolId, request.teacherId());

        validateConflicts(
            schoolId, classId, teacher, request.dayOfWeek(),
            request.startTime(), request.endTime(), request.room(), entryId);

        entry.update(
            assignment, teacher, request.dayOfWeek(),
            request.startTime(), request.endTime(),
            normalizeRoom(request.room()));

        return new TimetableEntryResponse(timetableRepository.save(entry));
    }

    @Transactional
    public void delete(
            Long schoolId, Long classId, Long entryId, Long requesterId,
            boolean platformAdmin) {

        lockSchool(schoolId);
        getAuthorizedClass(schoolId, classId, requesterId, platformAdmin);

        TimetableEntry entry = timetableRepository
            .findByIdAndSchoolClass_Id(entryId, classId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Timetable entry not found."));

        timetableRepository.delete(entry);
    }

    private SchoolClass getAuthorizedClass(
            Long schoolId, Long classId, Long requesterId,
            boolean platformAdmin) {

        School school = schoolRepository.findById(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This school is not active.");
        }

        authorize(schoolId, requesterId, platformAdmin);

        return classRepository.findByIdAndSchool_Id(classId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Class not found in this school."));
    }

    private void authorize(
            Long schoolId, Long requesterId, boolean platformAdmin) {

        if (platformAdmin) return;

        SchoolMembership membership = membershipRepository
            .findByUser_IdAndSchool_Id(requesterId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "You do not belong to this school."));

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getRole() != SchoolRole.SCHOOL_ADMIN) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only active school administrators can manage timetables.");
        }
    }

    private ClassSubject getClassSubject(Long classId, Long assignmentId) {
        return classSubjectRepository
            .findByIdAndSchoolClass_Id(assignmentId, classId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Subject is not assigned to this class."));
    }

    private TeacherProfile getTeacher(Long schoolId, Long teacherId) {
        if (teacherId == null) return null;

        return teacherRepository.findByIdAndMembership_School_Id(
                teacherId, schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Teacher not found in this school."));
    }

    private void validateTimes(LocalTime start, LocalTime end) {
        if (!start.isBefore(end)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Start time must be earlier than end time.");
        }
    }

    private void validateConflicts(
            Long schoolId, Long classId, TeacherProfile teacher,
            java.time.DayOfWeek day, LocalTime start, LocalTime end,
            String room, Long excludeId) {

        if (timetableRepository.hasClassConflict(
                classId, day, start, end, excludeId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This class already has a timetable entry during that period.");
        }

        if (teacher != null && timetableRepository.hasTeacherConflict(
                teacher.getId(), day, start, end, excludeId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This teacher is already scheduled during that period.");
        }

        if (room != null && !room.isBlank()
                && timetableRepository.hasRoomConflict(
                    schoolId, room.trim(), day, start, end, excludeId)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This room is already booked during that period.");
        }
    }

    private String normalizeRoom(String room) {
        return room == null || room.isBlank() ? null : room.trim();
    }

    private void lockSchool(Long schoolId) {
        schoolRepository.findByIdForUpdate(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));
    }

}
