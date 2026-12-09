package com.subsidy.platform.compliance.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "compliance_submission")
public class ComplianceSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "installment_id", nullable = false, updatable = false)
    private Long installmentId;

    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;

    @Column(nullable = false, length = 1000, updatable = false)
    private String description;

    @Column(name = "document_ref", nullable = false, length = 255, updatable = false)
    private String documentRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubmissionStatus status;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "review_comment", length = 500)
    private String reviewComment;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected ComplianceSubmission() {
    }

    public ComplianceSubmission(Long installmentId, Long applicationId, String description, String documentRef) {
        this.installmentId = installmentId;
        this.applicationId = applicationId;
        this.description = description;
        this.documentRef = documentRef;
        this.status = SubmissionStatus.SUBMITTED;
        this.submittedAt = Instant.now();
    }

    /** Records the officer's decision. Can only happen once. */
    public void review(SubmissionStatus result, Long reviewedBy, String comment) {
        this.status = result;
        this.reviewedBy = reviewedBy;
        this.reviewComment = comment;
        this.reviewedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getInstallmentId() { return installmentId; }
    public Long getApplicationId() { return applicationId; }
    public String getDescription() { return description; }
    public String getDocumentRef() { return documentRef; }
    public SubmissionStatus getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Long getReviewedBy() { return reviewedBy; }
    public String getReviewComment() { return reviewComment; }
    public Instant getReviewedAt() { return reviewedAt; }
}