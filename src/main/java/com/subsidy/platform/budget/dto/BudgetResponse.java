package com.subsidy.platform.budget.dto;

import java.math.BigDecimal;

public record BudgetResponse(
        Long schemeId,
        Long districtId,
        BigDecimal allocated,
        BigDecimal reserved,
        BigDecimal committed,
        BigDecimal disbursed,
        BigDecimal available
) {
    public static BudgetResponse of(Long schemeId, Long districtId, BigDecimal allocated,
                                    BigDecimal reserved, BigDecimal committed, BigDecimal disbursed) {
        return new BudgetResponse(schemeId, districtId, allocated, reserved, committed, disbursed,
                allocated.subtract(reserved).subtract(committed).subtract(disbursed));
    }
}