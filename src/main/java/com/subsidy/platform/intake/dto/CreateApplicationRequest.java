package com.subsidy.platform.intake.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateApplicationRequest(
        @NotNull Long beneficiaryId,
        @NotNull Long schemeId,
        @NotNull @DecimalMin("0.01") BigDecimal amountRequested,
        @DecimalMin("0.00") BigDecimal landAreaAcres
) {
}