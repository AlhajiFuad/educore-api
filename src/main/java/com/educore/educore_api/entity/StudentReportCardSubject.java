package com.educore.educore_api.entity;

import java.math.BigDecimal;

import jakarta.persistence.*;

@Entity
@Table(
    name = "student_report_card_subjects",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_report_card_subject",
        columnNames = {"report_card_id", "subject_id"}
    )
)
public class StudentReportCardSubject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_card_id", nullable = false)
    private StudentReportCard reportCard;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "subject_name_snapshot", nullable = false, length = 150)
    private String subjectNameSnapshot;

    @Column(name = "subject_code_snapshot", length = 50)
    private String subjectCodeSnapshot;

    @Column(name = "assessment_count", nullable = false)
    private int assessmentCount;

    @Column(name = "total_score", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalScore;

    @Column(name = "total_max_score", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalMaxScore;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(length = 20)
    private String grade;

    @Column(length = 255)
    private String remark;

    protected StudentReportCardSubject() {
    }

    public StudentReportCardSubject(
            StudentReportCard reportCard,
            Subject subject,
            int assessmentCount,
            BigDecimal totalScore,
            BigDecimal totalMaxScore,
            BigDecimal percentage,
            String grade,
            String remark) {
        this.reportCard = reportCard;
        this.subject = subject;
        this.subjectNameSnapshot = subject.getName();
        this.subjectCodeSnapshot = subject.getCode();
        this.assessmentCount = assessmentCount;
        this.totalScore = totalScore;
        this.totalMaxScore = totalMaxScore;
        this.percentage = percentage;
        this.grade = grade;
        this.remark = remark;
    }

    public Long getId() { return id; }
    public StudentReportCard getReportCard() { return reportCard; }
    public Subject getSubject() { return subject; }
    public String getSubjectNameSnapshot() { return subjectNameSnapshot; }
    public String getSubjectCodeSnapshot() { return subjectCodeSnapshot; }
    public int getAssessmentCount() { return assessmentCount; }
    public BigDecimal getTotalScore() { return totalScore; }
    public BigDecimal getTotalMaxScore() { return totalMaxScore; }
    public BigDecimal getPercentage() { return percentage; }
    public String getGrade() { return grade; }
    public String getRemark() { return remark; }
}
