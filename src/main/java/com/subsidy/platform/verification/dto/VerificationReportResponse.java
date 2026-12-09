package com.subsidy.platform.verification.dto;

import com.subsidy.platform.verification.entity.VerificationReport;

import java.math.BigDecimal;
import java.time.Instant;

public record VerificationReportResponse(
        Long id,
        Long taskId,
        Long applicationId,
        BigDecimal gpsLatitude,
        BigDecimal gpsLongitude,
        BigDecimal claimedLandAcres,
        BigDecimal verifiedLandAcres,
        String findings,
        boolean contradictsClaim,
        Instant submittedAt
) {
    public static VerificationReportResponse from(VerificationReport r, BigDecimal claimedLandAcres) {
        return new VerificationReportResponse(r.getId(), r.getTaskId(), r.getApplicationId(),
                r.getGpsLatitude(), r.getGpsLongitude(), claimedLandAcres,
                r.getVerifiedLandAcres(), r.getFindings(), r.isContradictsClaim(),
                r.getSubmittedAt());
    }
}