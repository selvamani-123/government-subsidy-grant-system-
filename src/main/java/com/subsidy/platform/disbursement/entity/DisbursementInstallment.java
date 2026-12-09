package com.subsidy.platform.disbursement.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "disbursement_installment")
public class DisbursementInstallment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    @Column(name = "installment_no", nullable = false, updatable = false)
    private Integer installmentNo;

    @Column(nullable = false, precision = 5, scale = 2, updatable = false)
    private BigDecimal percentage;

    @Column(nullable = false, precision = 14, scale = 2, updatable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "release_condition", nullable = false, length = 30, updatable = false)
    private ReleaseCondition releaseCondition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InstallmentStatus status;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "payment_reference", length = 60)
    private String paymentReference;

    @Column(name = "is_simulated", nullable = false)
    private boolean isSimulated = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DisbursementInstallment() {
    }

    public DisbursementInstallment(Long applicationId, Integer installmentNo, BigDecimal percentage,
                                   BigDecimal amount, ReleaseCondition releaseCondition,
                                   InstallmentStatus status) {
        this.applicationId = applicationId;
        this.installmentNo = installmentNo;
        this.percentage = percentage;
        this.amount = amount;
        this.releaseCondition = releaseCondition;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public Integer getInstallmentNo() { return installmentNo; }
    public BigDecimal getPercentage() { return percentage; }
    public BigDecimal getAmount() { return amount; }
    public ReleaseCondition getReleaseCondition() { return releaseCondition; }

    public InstallmentStatus getStatus() { return status; }
    public void setStatus(InstallmentStatus status) { this.status = status; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public Instant getPaidAt() { return paidAt; }
    public void setPaidAt(Instant paidAt) { this.paidAt = paidAt; }

    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }

    public boolean isSimulated() { return isSimulated; }
    public void setSimulated(boolean isSimulated) { this.isSimulated = isSimulated; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}