package com.subsidy.platform.budget.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AllocateBudgetRequest(
        @NotNull Long districtId,
        @NotNull @DecimalMin("0.00") BigDecimal allocated
) {
}