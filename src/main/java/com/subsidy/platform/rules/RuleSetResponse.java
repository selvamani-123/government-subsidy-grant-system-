package com.subsidy.platform.rules;

import java.math.BigDecimal;
import java.util.List;

public record RuleSetResponse(
        Long schemeId,
        int version,
        int currentVersion,
        List<Integer> versions,
        long applicationsOnVersion,
        List<CriterionView> criteria,
        List<InstalmentView> instalments
) {
    public record CriterionView(Long id, String name, String type, Integer maxPoints, String description) {
    }

    public record InstalmentView(int installmentNo, BigDecimal percentage, String releaseCondition) {
    }
}