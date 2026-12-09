package com.subsidy.platform.scheme.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateSchemeRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description,
        @NotNull @DecimalMin("0.00") BigDecimal totalBudget,
        @NotNull @DecimalMin("0.00") BigDecimal minGrantAmount,
        @NotNull @DecimalMin("0.01") BigDecimal maxGrantAmount,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate) {
}