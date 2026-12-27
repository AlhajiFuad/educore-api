package com.educore.educore_api.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "school_classes")
public class SchoolClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 50)
    private String level;

    @Column(length = 50)
    private String stream;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_teacher_id")
    private TeacherProfile classTeacher;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public SchoolClass() {}

    public SchoolClass(
            School school,
            AcademicYear academicYear,
            String name,
            String level,
            String stream) {
        this.school = school;
        this.academicYear = academicYear;
        this.name = name;
        this.level = level;
        this.stream = stream;
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public String getName() { return name; }
    public String getLevel() { return level; }
    public String getStream() { return stream; }
    public TeacherProfile getClassTeacher() { return classTeacher; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setName(String name) { this.name = name; }
    public void setLevel(String level) { this.level = level; }
    public void setStream(String stream) { this.stream = stream; }
    public void setClassTeacher(TeacherProfile classTeacher) {
        this.classTeacher = classTeacher;
    }
}