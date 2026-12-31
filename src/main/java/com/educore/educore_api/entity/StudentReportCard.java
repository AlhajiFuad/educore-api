package com.educore.educore_api.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.educore.educore_api.enums.ReportCardStatus;

import jakarta.persistence.*;

@Entity
@Table(
    name = "student_report_cards",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_report_card_enrollment_term",
        columnNames = {"student_enrollment_id", "academic_term_id"}
    )
)
public class StudentReportCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_term_id", nullable = false)
    private AcademicTerm academicTerm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_enrollment_id", nullable = false)
    private StudentEnrollment studentEnrollment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportCardStatus status = ReportCardStatus.DRAFT;

    @Column(name = "total_score", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalScore = BigDecimal.ZERO;

    @Column(name = "total_max_score", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalMaxScore = BigDecimal.ZERO;

    @Column(name = "overall_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal overallPercentage = BigDecimal.ZERO;

    @Column(name = "overall_grade", length = 20)
    private String overallGrade;

    @Column(name = "overall_remark", length = 255)
    private String overallRemark;

    @Column(name = "teacher_remark", columnDefinition = "TEXT")
    private String teacherRemark;

    @Column(name = "headteacher_remark", columnDefinition = "TEXT")
    private String headteacherRemark;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "generated_by", nullable = false)
    private User generatedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_by")
    private User publishedBy;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected StudentReportCard() {
    }

    public StudentReportCard(
            School school,
            AcademicTerm academicTerm,
            StudentEnrollment studentEnrollment,
            User generatedBy) {
        this.school = school;
        this.academicTerm = academicTerm;
        this.studentEnrollment = studentEnrollment;
        this.generatedBy = generatedBy;
        this.generatedAt = LocalDateTime.now();
    }

    public void regenerate(
            BigDecimal totalScore,
            BigDecimal totalMaxScore,
            BigDecimal overallPercentage,
            String overallGrade,
            String overallRemark) {
        if (status == ReportCardStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "A published report card cannot be regenerated.");
        }
        this.totalScore = totalScore;
        this.totalMaxScore = totalMaxScore;
        this.overallPercentage = overallPercentage;
        this.overallGrade = overallGrade;
        this.overallRemark = overallRemark;
        this.generatedAt = LocalDateTime.now();
    }

    public void updateRemarks(String teacherRemark, String headteacherRemark) {
        if (status == ReportCardStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "A published report card cannot be changed.");
        }
        this.teacherRemark = teacherRemark;
        this.headteacherRemark = headteacherRemark;
    }

    public void publish(User publisher) {
        if (status == ReportCardStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "This report card has already been published.");
        }
        this.status = ReportCardStatus.PUBLISHED;
        this.publishedBy = publisher;
        this.publishedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public AcademicTerm getAcademicTerm() { return academicTerm; }
    public StudentEnrollment getStudentEnrollment() { return studentEnrollment; }
    public ReportCardStatus getStatus() { return status; }
    public BigDecimal getTotalScore() { return totalScore; }
    public BigDecimal getTotalMaxScore() { return totalMaxScore; }
    public BigDecimal getOverallPercentage() { return overallPercentage; }
    public String getOverallGrade() { return overallGrade; }
    public String getOverallRemark() { return overallRemark; }
    public String getTeacherRemark() { return teacherRemark; }
    public String getHeadteacherRemark() { return headteacherRemark; }
    public User getGeneratedBy() { return generatedBy; }
    public User getPublishedBy() { return publishedBy; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
