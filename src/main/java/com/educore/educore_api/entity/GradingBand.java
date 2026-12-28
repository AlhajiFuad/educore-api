
package com.educore.educore_api.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(
    name = "grading_bands",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_grading_band_school_grade",
        columnNames = {"school_id", "grade"}
    )
)
public class GradingBand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(nullable = false, length = 10)
    private String grade;

    @Column(name = "minimum_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal minimumPercentage;

    @Column(name = "maximum_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal maximumPercentage;

    @Column(nullable = false, length = 150)
    private String remark;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public GradingBand() {}

    public GradingBand(
            School school, String grade,
            BigDecimal minimumPercentage,
            BigDecimal maximumPercentage, String remark) {
        this.school = school;
        this.grade = grade;
        this.minimumPercentage = minimumPercentage;
        this.maximumPercentage = maximumPercentage;
        this.remark = remark;
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public String getGrade() { return grade; }
    public BigDecimal getMinimumPercentage() { return minimumPercentage; }
    public BigDecimal getMaximumPercentage() { return maximumPercentage; }
    public String getRemark() { return remark; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void update(
            String grade,
            BigDecimal minimumPercentage,
            BigDecimal maximumPercentage,
            String remark) {
        this.grade = grade;
        this.minimumPercentage = minimumPercentage;
        this.maximumPercentage = maximumPercentage;
        this.remark = remark;
    }
}
