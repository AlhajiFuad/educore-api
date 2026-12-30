package com.educore.educore_api.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import com.educore.educore_api.enums.CalendarEventType;

import jakarta.persistence.*;

@Entity
@Table(name = "school_calendar_events")
public class SchoolCalendarEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30)
    private CalendarEventType eventType;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    @Column(name = "all_day", nullable = false)
    private boolean allDay;

    @Column(length = 255)
    private String location;

    @Column(nullable = false)
    private boolean published;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public SchoolCalendarEvent() {}

    public SchoolCalendarEvent(
            School school, String title, String description,
            CalendarEventType eventType, LocalDateTime startAt,
            LocalDateTime endAt, boolean allDay, String location,
            Long createdBy) {
        this.school = school;
        this.title = title;
        this.description = description;
        this.eventType = eventType;
        this.startAt = startAt;
        this.endAt = endAt;
        this.allDay = allDay;
        this.location = location;
        this.createdBy = createdBy;
        this.published = false;
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public CalendarEventType getEventType() { return eventType; }
    public LocalDateTime getStartAt() { return startAt; }
    public LocalDateTime getEndAt() { return endAt; }
    public boolean isAllDay() { return allDay; }
    public String getLocation() { return location; }
    public boolean isPublished() { return published; }
    public Long getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void update(
            String title, String description, CalendarEventType eventType,
            LocalDateTime startAt, LocalDateTime endAt,
            boolean allDay, String location) {
        this.title = title;
        this.description = description;
        this.eventType = eventType;
        this.startAt = startAt;
        this.endAt = endAt;
        this.allDay = allDay;
        this.location = location;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }
}