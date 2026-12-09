package com.subsidy.platform.review.dto;

import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.review.entity.ApprovalAction;
import com.subsidy.platform.review.entity.ApprovalStage;
import com.subsidy.platform.review.entity.ReviewDecision;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long applicationId,
        ApprovalStage stage,
        ReviewDecision decision,
        String comment,
        ApplicationStatus newStatus,
        Instant decidedAt
) {
    public static ReviewResponse from(ApprovalAction a, ApplicationStatus newStatus) {
        return new ReviewResponse(a.getId(), a.getApplicationId(), a.getStage(), a.getDecision(),
                a.getComment(), newStatus, a.getDecidedAt());
    }
}