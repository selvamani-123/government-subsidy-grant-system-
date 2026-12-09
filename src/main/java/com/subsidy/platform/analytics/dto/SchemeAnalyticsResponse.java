package com.subsidy.platform.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

public record SchemeAnalyticsResponse(
        Long schemeId,
        BigDecimal totalAllocated,
        BigDecimal totalDisbursed,
        BigDecimal utilizationPercent,
        BigDecimal avgApprovalDays,
        List<DistrictSummary> districts,
        List<CountRow> applicationsByStatus,
        List<AmountRow> applicationsByCategory,
        List<AmountRow> installmentsByStatus,
        long pendingProofReviews,
        long overdueFieldVisits,
        List<String> alerts
) {
    public record DistrictSummary(
            Long districtId,
            BigDecimal allocated,
            BigDecimal reserved,
            BigDecimal committed,
            BigDecimal disbursed,
            BigDecimal available,
            BigDecimal utilizationPercent,
            BigDecimal avgApprovalDays
    ) {
    }

    public record CountRow(String key, long count) {
    }

    public record AmountRow(String key, long count, BigDecimal amount) {
    }
}