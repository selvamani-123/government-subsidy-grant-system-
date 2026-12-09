package com.subsidy.platform.rules;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/** What the admin fills in on the Scheme rules screen. No code, only choices and numbers. */
public record RuleSetRequest(
        @NotEmpty @Size(max = 12) List<@Valid CriterionInput> criteria,
        @NotEmpty @Size(max = 5) List<@Valid InstalmentInput> instalments
) {
    public record CriterionInput(
            @NotBlank @Size(max = 100) String name,
            @NotBlank String type,       // KNOCKOUT or WEIGHTED
            @NotBlank String field,      // annualIncome, landAreaAcres, amountRequested, category, firstTime
            String operator,             // LT, LTE, GT, GTE, LOWER_BETTER, HIGHER_BETTER, IN, IS_TRUE
            BigDecimal value,
            List<String> categories,
            Integer maxPoints
    ) {
    }

    public record InstalmentInput(
            @NotNull @DecimalMin("0.01") @DecimalMax("100") BigDecimal percentage,
            @NotBlank String releaseCondition
    ) {
    }
}