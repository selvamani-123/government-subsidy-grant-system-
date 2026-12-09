package com.subsidy.platform.compliance.dto;

import com.subsidy.platform.compliance.entity.ComplianceSubmission;
import com.subsidy.platform.compliance.entity.SubmissionStatus;

import java.time.Instant;

public record SubmissionResponse(
        Long id,
        Long installmentId,
        Long applicationId,
        String description,
        String documentRef,
        SubmissionStatus status,
        Instant submittedAt,
        String reviewComment,
        Instant reviewedAt
) {
    public static SubmissionResponse from(ComplianceSubmission s) {
        return new SubmissionResponse(s.getId(), s.getInstallmentId(), s.getApplicationId(),
                s.getDescription(), s.getDocumentRef(), s.getStatus(), s.getSubmittedAt(),
                s.getReviewComment(), s.getReviewedAt());
    }
}