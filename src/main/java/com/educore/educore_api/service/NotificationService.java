package com.educore.educore_api.service;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.educore.educore_api.dto.NotificationResponse;
import com.educore.educore_api.entity.*;
import com.educore.educore_api.enums.*;
import com.educore.educore_api.repository.*;

@Service
public class NotificationService {

    private final SchoolNotificationRepository notificationRepository;
    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;
    private final StudentGuardianRepository guardianRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentFeeAssignmentRepository assignmentRepository;
    private final FeePaymentRepository paymentRepository;
    private final SchoolAnnouncementRepository announcementRepository;

    public NotificationService(
            SchoolNotificationRepository notificationRepository,
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository,
            StudentGuardianRepository guardianRepository,
            StudentProfileRepository studentProfileRepository,
            StudentFeeAssignmentRepository assignmentRepository,
            FeePaymentRepository paymentRepository,
            SchoolAnnouncementRepository announcementRepository) {
        this.notificationRepository = notificationRepository;
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
        this.guardianRepository = guardianRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.assignmentRepository = assignmentRepository;
        this.paymentRepository = paymentRepository;
        this.announcementRepository = announcementRepository;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(
            Long schoolId, Long userId, boolean unreadOnly) {

        SchoolMembership membership = getActiveMembership(schoolId, userId);

        List<SchoolNotification> notifications = unreadOnly
            ? notificationRepository
                .findAllBySchool_IdAndRecipientMembership_IdAndReadFalseOrderByCreatedAtDesc(
                    schoolId, membership.getId())
            : notificationRepository
                .findAllBySchool_IdAndRecipientMembership_IdOrderByCreatedAtDesc(
                    schoolId, membership.getId());

        return notifications.stream().map(NotificationResponse::new).toList();
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotificationsPage(
            Long schoolId, Long userId, boolean unreadOnly, Pageable pageable) {
        SchoolMembership membership = getActiveMembership(schoolId, userId);

        Pageable safePageable = PageRequest.of(
                pageable.getPageNumber(),
                Math.min(pageable.getPageSize(), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<SchoolNotification> notifications = unreadOnly
                ? notificationRepository
                    .findAllBySchool_IdAndRecipientMembership_IdAndReadFalse(
                        schoolId, membership.getId(), safePageable)
                : notificationRepository
                    .findAllBySchool_IdAndRecipientMembership_Id(
                        schoolId, membership.getId(), safePageable);

        return notifications.map(NotificationResponse::new);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long schoolId, Long userId) {
        SchoolMembership membership = getActiveMembership(schoolId, userId);
        return notificationRepository.countBySchool_IdAndRecipientMembership_IdAndReadFalse(
            schoolId, membership.getId());
    }

    @Transactional
    public NotificationResponse markRead(
            Long schoolId, Long notificationId, Long userId) {

        SchoolMembership membership = getActiveMembership(schoolId, userId);

        SchoolNotification notification = notificationRepository
            .findByIdAndSchool_IdAndRecipientMembership_Id(
                notificationId, schoolId, membership.getId())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Notification not found."));

        notification.markRead();
        return new NotificationResponse(notificationRepository.save(notification));
    }

    @Transactional
    public int markAllRead(Long schoolId, Long userId) {
        SchoolMembership membership = getActiveMembership(schoolId, userId);

        List<SchoolNotification> notifications = notificationRepository
            .findAllBySchool_IdAndRecipientMembership_IdAndReadFalseOrderByCreatedAtDesc(
                schoolId, membership.getId());

        notifications.forEach(SchoolNotification::markRead);
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    @Transactional
    public void notifyStudentAndGuardians(
            StudentProfile student,
            NotificationType type,
            String title,
            String message) {

        School school = student.getSchool();
        SchoolMembership studentMembership = student.getMembership();

        if (studentMembership.getStatus() == MembershipStatus.ACTIVE
                && studentMembership.getRole() == SchoolRole.STUDENT) {
            create(school, studentMembership, student, type, title, message);
        }

        List<StudentGuardian> guardians =
            guardianRepository.findAllByStudent_IdAndSchool_IdOrderByCreatedAtAsc(
                student.getId(), school.getId());

        for (StudentGuardian guardian : guardians) {
            SchoolMembership parent = guardian.getParentMembership();

            if (guardian.isCanAccessPortal()
                    && parent.getStatus() == MembershipStatus.ACTIVE
                    && parent.getRole() == SchoolRole.PARENT) {
                create(school, parent, student, type, title, message);
            }
        }
    }

    @Transactional
    public void notifySchoolStudentsAndParents(
            Long schoolId,
            NotificationType type,
            String title,
            String message) {

        School school = schoolRepository.findById(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));

        List<StudentProfile> students =
            studentProfileRepository.findAllBySchool_IdOrderByAdmissionNumberAsc(
                schoolId);

        for (StudentProfile student : students) {
            SchoolMembership studentMembership = student.getMembership();

            if (studentMembership.getStatus() == MembershipStatus.ACTIVE
                    && studentMembership.getRole() == SchoolRole.STUDENT) {
                notifyStudentAndGuardians(student, type, title, message);
            }
        }
    }


    @Transactional
    public int dispatchDueAnnouncementNotifications() {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        List<SchoolAnnouncement> announcements =
            announcementRepository.findAllDueForNotification(now);

        int created = 0;

        for (SchoolAnnouncement announcement : announcements) {
            created += notifyAnnouncementRecipients(announcement);
        }

        return created;
    }

    @Transactional
    public int notifyAnnouncement(SchoolAnnouncement announcement) {
        if (!announcement.isPublished()) {
            return 0;
        }

        java.time.LocalDateTime now = java.time.LocalDateTime.now();

        if (announcement.getPublishAt() != null
                && announcement.getPublishAt().isAfter(now)) {
            return 0;
        }

        if (announcement.getExpiresAt() != null
                && announcement.getExpiresAt().isBefore(now)) {
            return 0;
        }

        return notifyAnnouncementRecipients(announcement);
    }

    private int notifyAnnouncementRecipients(SchoolAnnouncement announcement) {
        School school = announcement.getSchool();
        List<StudentProfile> students =
            studentProfileRepository.findAllBySchool_IdOrderByAdmissionNumberAsc(
                school.getId());

        String title = "New school announcement: " + announcement.getTitle();
        String message = announcement.getContent();
        int created = 0;

        for (StudentProfile student : students) {
            SchoolMembership studentMembership = student.getMembership();

            if (studentMembership.getStatus() == MembershipStatus.ACTIVE
                    && studentMembership.getRole() == SchoolRole.STUDENT
                    && createAnnouncementIfAbsent(
                        school, studentMembership, student,
                        title, message, announcement.getId())) {
                created++;
            }

            List<StudentGuardian> guardians =
                guardianRepository.findAllByStudent_IdAndSchool_IdOrderByCreatedAtAsc(
                    student.getId(), school.getId());

            for (StudentGuardian guardian : guardians) {
                SchoolMembership parent = guardian.getParentMembership();

                if (guardian.isCanAccessPortal()
                        && parent.getStatus() == MembershipStatus.ACTIVE
                        && parent.getRole() == SchoolRole.PARENT
                        && createAnnouncementIfAbsent(
                            school, parent, student,
                            title, message, announcement.getId())) {
                    created++;
                }
            }
        }

        return created;
    }

    private boolean createAnnouncementIfAbsent(
            School school,
            SchoolMembership recipient,
            StudentProfile student,
            String title,
            String message,
            Long announcementId) {

        boolean exists = notificationRepository
            .existsBySchool_IdAndRecipientMembership_IdAndTypeAndRelatedEntityId(
                school.getId(),
                recipient.getId(),
                NotificationType.ANNOUNCEMENT,
                announcementId);

        if (exists) {
            return false;
        }

        notificationRepository.save(new SchoolNotification(
            school,
            recipient,
            student,
            NotificationType.ANNOUNCEMENT,
            title,
            message,
            announcementId));

        return true;
    }

    @Transactional
    public int sendOverdueFeeReminders(
            Long schoolId,
            Long requesterId,
            boolean platformAdmin,
            LocalDate asOf) {

        School school = schoolRepository.findById(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This school is not active.");
        }

        if (!platformAdmin) {
            SchoolMembership requester = membershipRepository
                .findByUser_IdAndSchool_Id(requesterId, schoolId)
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "An active school membership is required."));

            if (requester.getRole() != SchoolRole.SCHOOL_ADMIN) {
                throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only school administrators can send fee reminders.");
            }
        }

        LocalDate reportDate = asOf == null ? LocalDate.now() : asOf;
        int created = 0;

        List<StudentFeeAssignment> assignments =
            assignmentRepository
                .findAllByEnrollment_Student_School_IdOrderByCreatedAtDesc(
                    schoolId);

        for (StudentFeeAssignment assignment : assignments) {
            if (assignment.isWaived()
                    || assignment.getFeeStructure().getDueDate() == null
                    || !assignment.getFeeStructure().getDueDate().isBefore(reportDate)) {
                continue;
            }

            BigDecimal paid = paymentRepository.sumCompletedPayments(
                assignment.getId());

            BigDecimal outstanding = assignment.getAmountDue().subtract(paid);

            if (outstanding.signum() <= 0) {
                continue;
            }

            StudentProfile student = assignment.getEnrollment().getStudent();
            String feeName = assignment.getFeeStructure().getName();
            String currency = assignment.getFeeStructure().getCurrency();

            String title = "Overdue fee reminder";
            String message = feeName + " is overdue. Outstanding balance: "
                + currency + " " + outstanding.toPlainString()
                + ". Please contact the school to arrange payment.";

            SchoolMembership studentMembership = student.getMembership();

            if (studentMembership.getStatus() == MembershipStatus.ACTIVE
                    && studentMembership.getRole() == SchoolRole.STUDENT
                    && createFeeReminderIfAbsent(
                        school, studentMembership, student,
                        title, message, assignment.getId())) {
                created++;
            }

            List<StudentGuardian> guardians =
                guardianRepository.findAllByStudent_IdAndSchool_IdOrderByCreatedAtAsc(
                    student.getId(), schoolId);

            for (StudentGuardian guardian : guardians) {
                SchoolMembership parent = guardian.getParentMembership();

                if (guardian.isCanAccessPortal()
                        && parent.getStatus() == MembershipStatus.ACTIVE
                        && parent.getRole() == SchoolRole.PARENT
                        && createFeeReminderIfAbsent(
                            school, parent, student,
                            title, message, assignment.getId())) {
                    created++;
                }
            }
        }

        return created;
    }

    private boolean createFeeReminderIfAbsent(
            School school,
            SchoolMembership recipient,
            StudentProfile student,
            String title,
            String message,
            Long assignmentId) {

        boolean exists = notificationRepository
            .existsBySchool_IdAndRecipientMembership_IdAndTypeAndRelatedEntityId(
                school.getId(),
                recipient.getId(),
                NotificationType.FEE_REMINDER,
                assignmentId);

        if (exists) {
            return false;
        }

        notificationRepository.save(new SchoolNotification(
            school,
            recipient,
            student,
            NotificationType.FEE_REMINDER,
            title,
            message,
            assignmentId));

        return true;
    }

    private void create(
            School school,
            SchoolMembership recipient,
            StudentProfile student,
            NotificationType type,
            String title,
            String message) {

        notificationRepository.save(new SchoolNotification(
            school, recipient, student, type, title, message));
    }

    private SchoolMembership getActiveMembership(Long schoolId, Long userId) {
        School school = schoolRepository.findById(schoolId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "School not found."));

        if (school.getOnboardingStatus() != SchoolOnboardingStatus.ACTIVE) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "This school is not active.");
        }

        return membershipRepository.findByUser_IdAndSchool_Id(userId, schoolId)
            .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.FORBIDDEN, "An active school membership is required."));
    }
}
