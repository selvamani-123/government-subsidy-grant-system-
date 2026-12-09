package com.subsidy.platform.finance.dto;

import com.subsidy.platform.disbursement.dto.InstallmentResponse;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.review.entity.ApprovalAction;
import com.subsidy.platform.review.entity.ApprovalStage;
import com.subsidy.platform.review.entity.ReviewDecision;

import java.time.Instant;
import java.util.List;

public record FinanceDecisionResponse(
        Long id,
        Long applicationId,
        ApprovalStage stage,
        ReviewDecision decision,
        String comment,
        ApplicationStatus newStatus,
        Instant decidedAt,
        List<InstallmentResponse> installments
) {
    public static FinanceDecisionResponse from(ApprovalAction a, ApplicationStatus newStatus,
                                               List<InstallmentResponse> installments) {
        return new FinanceDecisionResponse(a.getId(), a.getApplicationId(), a.getStage(),
                a.getDecision(), a.getComment(), newStatus, a.getDecidedAt(), installments);
    }
}