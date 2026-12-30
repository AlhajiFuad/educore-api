package com.educore.educore_api.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.educore.educore_api.enums.PaymentMethod;
import com.educore.educore_api.enums.PaymentStatus;

import jakarta.persistence.*;

@Entity
@Table(name = "fee_payments")
public class FeePayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "school_id", nullable = false)
    private Long schoolId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_assignment_id", nullable = false)
    private StudentFeeAssignment feeAssignment;

    @Column(name = "receipt_number", nullable = false, unique = true, length = 50)
    private String receiptNumber;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Column(name = "reference_number", length = 150)
    private String referenceNumber;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.COMPLETED;

    @Column(name = "recorded_by_user_id", nullable = false)
    private Long recordedByUserId;

    @Column(name = "voided_by_user_id")
    private Long voidedByUserId;

    @Column(name = "void_reason", columnDefinition = "TEXT")
    private String voidReason;

    @Column(name = "voided_at")
    private LocalDateTime voidedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public FeePayment() {
    }

    public FeePayment(
            Long schoolId,
            StudentFeeAssignment feeAssignment,
            String receiptNumber,
            BigDecimal amount,
            PaymentMethod paymentMethod,
            String referenceNumber,
            String notes,
            LocalDate paymentDate,
            Long recordedByUserId) {

        this.schoolId = schoolId;
        this.feeAssignment = feeAssignment;
        this.receiptNumber = receiptNumber;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.referenceNumber = referenceNumber;
        this.notes = notes;
        this.paymentDate = paymentDate;
        this.recordedByUserId = recordedByUserId;
        this.status = PaymentStatus.COMPLETED;
    }

    public void voidPayment(
            Long requesterId,
            String reason,
            LocalDateTime voidedAt) {

        this.status = PaymentStatus.VOIDED;
        this.voidedByUserId = requesterId;
        this.voidReason = reason;
        this.voidedAt = voidedAt;
    }

    public Long getId() { return id; }
    public Long getSchoolId() { return schoolId; }
    public StudentFeeAssignment getFeeAssignment() { return feeAssignment; }
    public String getReceiptNumber() { return receiptNumber; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getReferenceNumber() { return referenceNumber; }
    public String getNotes() { return notes; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public PaymentStatus getStatus() { return status; }
    public Long getRecordedByUserId() { return recordedByUserId; }
    public Long getVoidedByUserId() { return voidedByUserId; }
    public String getVoidReason() { return voidReason; }
    public LocalDateTime getVoidedAt() { return voidedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}