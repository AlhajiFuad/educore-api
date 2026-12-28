
package com.educore.educore_api.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(
    name = "assessment_scores",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_assessment_student",
        columnNames = {"assessment_id", "student_enrollment_id"}
    )
)
public class AssessmentScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_enrollment_id", nullable = false)
    private StudentEnrollment studentEnrollment;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal score;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by", nullable = false)
    private User recordedBy;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public AssessmentScore() {}

    public AssessmentScore(
            Assessment assessment,
            StudentEnrollment studentEnrollment,
            BigDecimal score,
            User recordedBy) {
        this.assessment = assessment;
        this.studentEnrollment = studentEnrollment;
        this.score = score;
        this.recordedBy = recordedBy;
    }

    public Long getId() { return id; }
    public Assessment getAssessment() { return assessment; }
    public StudentEnrollment getStudentEnrollment() {
        return studentEnrollment;
    }
    public BigDecimal getScore() { return score; }
    public User getRecordedBy() { return recordedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setScore(BigDecimal score) { this.score = score; }
}
