package com.subsidy.platform.verification.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateVerificationReportRequest(
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal gpsLatitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal gpsLongitude,
        @DecimalMin("0.00") BigDecimal verifiedLandAcres,
        @NotBlank @Size(max = 1000) String findings,
        boolean contradictsClaim
) {
}