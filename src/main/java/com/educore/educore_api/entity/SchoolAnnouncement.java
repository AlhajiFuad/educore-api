package com.educore.educore_api.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import jakarta.persistence.*;

@Entity
@Table(name = "school_announcements")
public class SchoolAnnouncement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private boolean published;

    @Column(name = "publish_at")
    private LocalDateTime publishAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public SchoolAnnouncement() {}

    public SchoolAnnouncement(
            School school, String title, String content,
            LocalDateTime publishAt, LocalDateTime expiresAt,
            Long createdBy) {
        this.school = school;
        this.title = title;
        this.content = content;
        this.publishAt = publishAt;
        this.expiresAt = expiresAt;
        this.createdBy = createdBy;
        this.published = false;
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public boolean isPublished() { return published; }
    public LocalDateTime getPublishAt() { return publishAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public Long getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void update(
            String title, String content,
            LocalDateTime publishAt, LocalDateTime expiresAt) {
        this.title = title;
        this.content = content;
        this.publishAt = publishAt;
        this.expiresAt = expiresAt;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }
}