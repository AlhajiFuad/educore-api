package com.educore.educore_api.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.educore.educore_api.enums.NotificationType;

import jakarta.persistence.*;

@Entity
@Table(name = "school_notifications")
public class SchoolNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_membership_id", nullable = false)
    private SchoolMembership recipientMembership;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private StudentProfile student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "related_entity_id")
    private Long relatedEntityId;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected SchoolNotification() {}

    public SchoolNotification(
            School school,
            SchoolMembership recipientMembership,
            StudentProfile student,
            NotificationType type,
            String title,
            String message) {
        this.school = school;
        this.recipientMembership = recipientMembership;
        this.student = student;
        this.type = type;
        this.title = title;
        this.message = message;
    }

    public SchoolNotification(
            School school,
            SchoolMembership recipientMembership,
            StudentProfile student,
            NotificationType type,
            String title,
            String message,
            Long relatedEntityId) {
        this(school, recipientMembership, student, type, title, message);
        this.relatedEntityId = relatedEntityId;
    }

    public void markRead() {
        if (!read) {
            read = true;
            readAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public SchoolMembership getRecipientMembership() { return recipientMembership; }
    public StudentProfile getStudent() { return student; }
    public NotificationType getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public Long getRelatedEntityId() { return relatedEntityId; }
    public boolean isRead() { return read; }
    public LocalDateTime getReadAt() { return readAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
