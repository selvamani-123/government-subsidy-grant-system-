package com.subsidy.platform.tracking;

import java.math.BigDecimal;
import java.time.Instant;

/** What a citizen may see. No ID number, no address, no officer names. */
public record TrackResponse(
        String applicationNumber,
        String applicantName,
        String schemeName,
        String districtName,
        String status,
        Instant submittedAt,
        Instant lastUpdatedAt,
        BigDecimal amountRequested,
        BigDecimal amountDisbursed,
        int installmentsPaid,
        int installmentsTotal,
        String nextStep
) {
}