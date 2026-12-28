

package com.educore.educore_api.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import com.educore.educore_api.enums.AttendanceStatus;

import jakarta.persistence.*;

@Entity
@Table(
    name = "attendance_records",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_attendance_enrollment_date",
        columnNames = {"student_enrollment_id", "attendance_date"}
    )
)
public class AttendanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_enrollment_id", nullable = false)
    private StudentEnrollment studentEnrollment;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttendanceStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by", nullable = false)
    private User recordedBy;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public AttendanceRecord() {}

    public AttendanceRecord(
            StudentEnrollment studentEnrollment,
            LocalDate attendanceDate,
            AttendanceStatus status,
            User recordedBy) {
        this.studentEnrollment = studentEnrollment;
        this.attendanceDate = attendanceDate;
        this.status = status;
        this.recordedBy = recordedBy;
    }

    public Long getId() { return id; }
    public StudentEnrollment getStudentEnrollment() { return studentEnrollment; }
    public LocalDate getAttendanceDate() { return attendanceDate; }
    public AttendanceStatus getStatus() { return status; }
    public User getRecordedBy() { return recordedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setStatus(AttendanceStatus status) {
        this.status = status;
    }
}
