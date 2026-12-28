package com.educore.educore_api.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(
    name = "class_subjects",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_class_subject",
        columnNames = {"school_class_id", "subject_id"}
    )
)
public class ClassSubject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "assigned_at", insertable = false, updatable = false)
    private LocalDateTime assignedAt;

    public ClassSubject() {}

    public ClassSubject(SchoolClass schoolClass, Subject subject) {
        this.schoolClass = schoolClass;
        this.subject = subject;
    }

    public Long getId() { return id; }
    public SchoolClass getSchoolClass() { return schoolClass; }
    public Subject getSubject() { return subject; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
}