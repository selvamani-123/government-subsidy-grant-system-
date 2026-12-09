package com.subsidy.platform.finance.dto;

import com.subsidy.platform.review.entity.ReviewDecision;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FinanceDecisionRequest(
        @NotNull ReviewDecision decision,
        @NotBlank @Size(max = 400) String comment
) {
}