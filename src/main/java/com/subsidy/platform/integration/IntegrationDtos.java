package com.subsidy.platform.integration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

/** Request and response shapes for external systems. */
public final class IntegrationDtos {

    private IntegrationDtos() {
    }

    public record TreasuryStatusRequest(
            @NotBlank @Size(max = 60) String paymentReference,
            @NotBlank @Pattern(regexp = "SUCCESS|FAILED", message = "Status must be SUCCESS or FAILED") String status,
            @Size(max = 200) String reason
    ) {
    }

    public record TreasuryStatusResponse(String paymentReference, String result, String installmentStatus, String message) {
    }

    public record DisbursementLine(String paymentReference, String applicationNumber, int installmentNo,
                                   BigDecimal amount, Instant paidAt, String district) {
    }

    public record LookupRequest(
            @NotBlank @Pattern(regexp = "\\d{12}", message = "National ID must be 12 digits") String nationalId
    ) {
    }

    public record LookupResponse(boolean registered, String maskedNationalId, String district,
                                 int openApplications, int sanctionedApplications) {
    }
}