package com.educore.educore_api.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import jakarta.persistence.*;

@Entity
@Table(name = "teacher_profiles")
public class TeacherProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "membership_id", nullable = false, unique = true)
    private SchoolMembership membership;

    @Column(name = "employee_number", length = 50)
    private String employeeNumber;

    @Column(length = 150)
    private String qualification;

    @Column(length = 150)
    private String specialization;

    @Column(name = "employment_date")
    private LocalDate employmentDate;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public TeacherProfile() {}

    public TeacherProfile(
            SchoolMembership membership,
            String employeeNumber,
            String qualification,
            String specialization,
            LocalDate employmentDate) {

        this.membership = membership;
        this.employeeNumber = employeeNumber;
        this.qualification = qualification;
        this.specialization = specialization;
        this.employmentDate = employmentDate;
    }

    public Long getId() {
        return id;
    }

    public SchoolMembership getMembership() {
        return membership;
    }

    public String getEmployeeNumber() {
        return employeeNumber;
    }

    public void setEmployeeNumber(String employeeNumber) {
        this.employeeNumber = employeeNumber;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public LocalDate getEmploymentDate() {
        return employmentDate;
    }

    public void setEmploymentDate(LocalDate employmentDate) {
        this.employmentDate = employmentDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}