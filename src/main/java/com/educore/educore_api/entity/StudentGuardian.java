package com.educore.educore_api.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.educore.educore_api.enums.GuardianRelationship;

import jakarta.persistence.*;

@Entity
@Table(
    name = "student_guardians",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_student_guardian",
        columnNames = {"student_id", "parent_membership_id"}
    )
)
public class StudentGuardian {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parent_membership_id", nullable = false)
    private SchoolMembership parentMembership;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private GuardianRelationship relationship;

    @Column(name = "is_primary_contact", nullable = false)
    private boolean primaryContact = false;

    @Column(name = "is_emergency_contact", nullable = false)
    private boolean emergencyContact = false;

    @Column(name = "can_access_portal", nullable = false)
    private boolean canAccessPortal = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected StudentGuardian() {
    }

    public StudentGuardian(
            School school,
            StudentProfile student,
            SchoolMembership parentMembership,
            GuardianRelationship relationship,
            boolean primaryContact,
            boolean emergencyContact,
            boolean canAccessPortal) {
        this.school = school;
        this.student = student;
        this.parentMembership = parentMembership;
        this.relationship = relationship;
        this.primaryContact = primaryContact;
        this.emergencyContact = emergencyContact;
        this.canAccessPortal = canAccessPortal;
    }

    public Long getId() {
        return id;
    }

    public School getSchool() {
        return school;
    }

    public StudentProfile getStudent() {
        return student;
    }

    public SchoolMembership getParentMembership() {
        return parentMembership;
    }

    public GuardianRelationship getRelationship() {
        return relationship;
    }

    public boolean isPrimaryContact() {
        return primaryContact;
    }

    public boolean isEmergencyContact() {
        return emergencyContact;
    }

    public boolean isCanAccessPortal() {
        return canAccessPortal;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setRelationship(GuardianRelationship relationship) {
        this.relationship = relationship;
    }

    public void setPrimaryContact(boolean primaryContact) {
        this.primaryContact = primaryContact;
    }

    public void setEmergencyContact(boolean emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public void setCanAccessPortal(boolean canAccessPortal) {
        this.canAccessPortal = canAccessPortal;
    }
}