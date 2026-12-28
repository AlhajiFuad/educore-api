package com.educore.educore_api.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import com.educore.educore_api.enums.EnrollmentStatus;

import jakarta.persistence.*;

@Entity
@Table(name = "student_enrollments")
public class StudentEnrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    @Column(name = "enrolled_at", nullable = false)
    private LocalDate enrolledAt = LocalDate.now();

    @Column(name = "left_at")
    private LocalDate leftAt;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public StudentEnrollment() {}

    public StudentEnrollment(
            StudentProfile student,
            SchoolClass schoolClass,
            AcademicYear academicYear) {
        this.student = student;
        this.schoolClass = schoolClass;
        this.academicYear = academicYear;
    }

    public Long getId() { return id; }
    public StudentProfile getStudent() { return student; }
    public SchoolClass getSchoolClass() { return schoolClass; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public EnrollmentStatus getStatus() { return status; }
    public LocalDate getEnrolledAt() { return enrolledAt; }
    public LocalDate getLeftAt() { return leftAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setStatus(EnrollmentStatus status) {
        this.status = status;
        this.leftAt = status == EnrollmentStatus.ACTIVE ? null : LocalDate.now();
    }
}
