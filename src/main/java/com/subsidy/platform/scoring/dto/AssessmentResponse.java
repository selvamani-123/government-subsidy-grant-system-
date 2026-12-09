package com.subsidy.platform.scoring.dto;

import com.subsidy.platform.scoring.entity.AssessmentRouting;
import com.subsidy.platform.scoring.entity.CriterionResult;
import com.subsidy.platform.scoring.entity.EligibilityAssessment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AssessmentResponse(
        Long assessmentId,
        Long applicationId,
        Integer schemeVersion,
        boolean knockoutPassed,
        BigDecimal totalScore,
        AssessmentRouting routing,
        Instant assessedAt,
        List<CriterionResultResponse> criteria
) {

    public record CriterionResultResponse(
            String name,
            String type,
            Boolean passed,
            BigDecimal pointsEarned,
            Integer maxPoints,
            String detail
    ) {
        public static CriterionResultResponse from(CriterionResult r) {
            return new CriterionResultResponse(
                    r.getCriterionName(), r.getCriterionType(), r.getPassed(),
                    r.getPointsEarned(), r.getMaxPoints(), r.getDetail());
        }
    }

    public static AssessmentResponse from(EligibilityAssessment a, List<CriterionResult> results) {
        return new AssessmentResponse(
                a.getId(),
                a.getApplicationId(),
                a.getSchemeVersion(),
                a.isKnockoutPassed(),
                a.getTotalScore(),
                a.getRouting(),
                a.getAssessedAt(),
                results.stream().map(CriterionResultResponse::from).toList()
        );
    }
}