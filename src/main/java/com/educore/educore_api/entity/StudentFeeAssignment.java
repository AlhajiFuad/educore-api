
package com.educore.educore_api.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import com.educore.educore_api.enums.DiscountType;

import jakarta.persistence.*;

@Entity
@Table(name = "student_fee_assignments")
public class StudentFeeAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private StudentEnrollment enrollment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_structure_id", nullable = false)
    private FeeStructure feeStructure;

    @Column(name = "fee_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal feeAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private DiscountType discountType = DiscountType.NONE;

    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "amount_due", nullable = false, precision = 12, scale = 2)
    private BigDecimal amountDue;

    @Column(nullable = false)
    private boolean waived;

    @Column(name = "waiver_reason", columnDefinition = "TEXT")
    private String waiverReason;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    public StudentFeeAssignment() {}

    public StudentFeeAssignment(
            StudentEnrollment enrollment,
            FeeStructure feeStructure,
            BigDecimal feeAmount,
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal discountAmount,
            BigDecimal amountDue,
            boolean waived,
            String waiverReason) {

        this.enrollment = enrollment;
        this.feeStructure = feeStructure;
        this.feeAmount = feeAmount;
        updateDiscount(
                discountType,
                discountValue,
                discountAmount,
                amountDue,
                waived,
                waiverReason
        );
    }

    public void updateDiscount(
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal discountAmount,
            BigDecimal amountDue,
            boolean waived,
            String waiverReason) {

        this.discountType = discountType;
        this.discountValue = discountValue;
        this.discountAmount = discountAmount;
        this.amountDue = amountDue;
        this.waived = waived;
        this.waiverReason = waiverReason;
    }

    public Long getId() { return id; }
    public StudentEnrollment getEnrollment() { return enrollment; }
    public FeeStructure getFeeStructure() { return feeStructure; }
    public BigDecimal getFeeAmount() { return feeAmount; }
    public DiscountType getDiscountType() { return discountType; }
    public BigDecimal getDiscountValue() { return discountValue; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getAmountDue() { return amountDue; }
    public boolean isWaived() { return waived; }
    public String getWaiverReason() { return waiverReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
