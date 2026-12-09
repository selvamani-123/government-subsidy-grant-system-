package com.subsidy.platform.intake.dto;

import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record ApplicationResponse(
        Long id,
        String applicationNumber,
        Long beneficiaryId,
        Long schemeId,
        Integer schemeVersion,
        Long districtId,
        ApplicationStatus status,
        BigDecimal amountRequested,
        BigDecimal landAreaAcres,
        Instant submittedAt,
        Instant createdAt
) {
    public static ApplicationResponse from(Application a) {
        return new ApplicationResponse(
                a.getId(),
                a.getApplicationNumber(),
                a.getBeneficiaryId(),
                a.getSchemeId(),
                a.getSchemeVersion(),
                a.getDistrictId(),
                a.getStatus(),
                a.getAmountRequested(),
                a.getLandAreaAcres(),
                a.getSubmittedAt(),
                a.getCreatedAt()
        );
    }
}