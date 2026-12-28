
package com.educore.educore_api.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.enums.AssessmentType;

import jakarta.persistence.*;

@Entity
@Table(name = "assessments")
public class Assessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_subject_id", nullable = false)
    private ClassSubject classSubject;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "assessment_type", nullable = false, length = 30)
    private AssessmentType assessmentType;

    @Column(name = "assessment_date", nullable = false)
    private LocalDate assessmentDate;

    @Column(name = "max_score", nullable = false, precision = 8, scale = 2)
    private BigDecimal maxScore;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public Assessment() {}

    public Assessment(
            ClassSubject classSubject,
            String title,
            String description,
            AssessmentType assessmentType,
            LocalDate assessmentDate,
            BigDecimal maxScore,
            User createdBy) {
        this.classSubject = classSubject;
        this.title = title;
        this.description = description;
        this.assessmentType = assessmentType;
        this.assessmentDate = assessmentDate;
        this.maxScore = maxScore;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public ClassSubject getClassSubject() { return classSubject; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public AssessmentType getAssessmentType() { return assessmentType; }
    public LocalDate getAssessmentDate() { return assessmentDate; }
    public BigDecimal getMaxScore() { return maxScore; }
    public User getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) {
        this.description = description;
    }
    public void setAssessmentType(AssessmentType assessmentType) {
        this.assessmentType = assessmentType;
    }
    public void setAssessmentDate(LocalDate assessmentDate) {
        this.assessmentDate = assessmentDate;
    }
    public void setMaxScore(BigDecimal maxScore) {
        this.maxScore = maxScore;
    }
}

