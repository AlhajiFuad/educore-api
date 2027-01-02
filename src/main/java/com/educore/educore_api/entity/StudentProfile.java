package com.educore.educore_api.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import jakarta.persistence.*;

@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @OneToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "membership_id", nullable = true, unique = true)
    private SchoolMembership membership;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(name = "admission_number", nullable = false, length = 50)
    private String admissionNumber;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(length = 20)
    private String gender;

    @Column(name = "guardian_name", length = 150)
    private String guardianName;

    @Column(name = "guardian_phone", length = 30)
    private String guardianPhone;

    @Column(name = "guardian_email", length = 150)
    private String guardianEmail;

    @Column(columnDefinition = "TEXT")
    private String address;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public StudentProfile() {}

    public StudentProfile(
            SchoolMembership membership,
            School school,
            String admissionNumber,
            LocalDate dateOfBirth,
            String gender,
            String guardianName,
            String guardianPhone,
            String guardianEmail,
            String address) {
        this.membership = membership;
        this.fullName = membership.getUser().getFullName();
        this.school = school;
        this.admissionNumber = admissionNumber;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.guardianName = guardianName;
        this.guardianPhone = guardianPhone;
        this.guardianEmail = guardianEmail;
        this.address = address;
    }

    public StudentProfile(
            String fullName,
            School school,
            String admissionNumber,
            LocalDate dateOfBirth,
            String gender,
            String guardianName,
            String guardianPhone,
            String guardianEmail,
            String address) {
        this.fullName = fullName;
        this.school = school;
        this.admissionNumber = admissionNumber;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.guardianName = guardianName;
        this.guardianPhone = guardianPhone;
        this.guardianEmail = guardianEmail;
        this.address = address;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public SchoolMembership getMembership() { return membership; }
    public School getSchool() { return school; }
    public String getAdmissionNumber() { return admissionNumber; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getGender() { return gender; }
    public String getGuardianName() { return guardianName; }
    public String getGuardianPhone() { return guardianPhone; }
    public String getGuardianEmail() { return guardianEmail; }
    public String getAddress() { return address; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setFullName(String value) { this.fullName = value; }
    public void setAdmissionNumber(String value) { this.admissionNumber = value; }
    public void setDateOfBirth(LocalDate value) { this.dateOfBirth = value; }
    public void setGender(String value) { this.gender = value; }
    public void setGuardianName(String value) { this.guardianName = value; }
    public void setGuardianPhone(String value) { this.guardianPhone = value; }
    public void setGuardianEmail(String value) { this.guardianEmail = value; }
    public void setAddress(String value) { this.address = value; }
}
