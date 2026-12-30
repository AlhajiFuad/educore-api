package com.educore.educore_api.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.enums.FeeCategory;

import jakarta.persistence.*;

@Entity
@Table(name = "fee_structures")
public class FeeStructure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private FeeCategory category;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "GHS";

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public FeeStructure() {}

    public FeeStructure(
            School school,
            SchoolClass schoolClass,
            AcademicYear academicYear,
            String name,
            FeeCategory category,
            String description,
            BigDecimal amount,
            LocalDate dueDate) {

        this.school = school;
        this.schoolClass = schoolClass;
        this.academicYear = academicYear;
        this.name = name;
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.currency = "GHS";
        this.dueDate = dueDate;
    }

    public void update(
            String name,
            FeeCategory category,
            String description,
            BigDecimal amount,
            LocalDate dueDate) {

        this.name = name;
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.dueDate = dueDate;
    }

    public Long getId() { return id; }
    public School getSchool() { return school; }
    public SchoolClass getSchoolClass() { return schoolClass; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public String getName() { return name; }
    public FeeCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}