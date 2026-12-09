package com.subsidy.platform.disbursement.dto;

import com.subsidy.platform.disbursement.entity.DisbursementInstallment;
import com.subsidy.platform.disbursement.entity.InstallmentStatus;
import com.subsidy.platform.disbursement.entity.ReleaseCondition;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record InstallmentResponse(
        Long id,
        Long applicationId,
        Integer installmentNo,
        BigDecimal percentage,
        BigDecimal amount,
        ReleaseCondition releaseCondition,
        InstallmentStatus status,
        LocalDate dueDate,
        Instant paidAt,
        String paymentReference,
        boolean isSimulated
) {
    public static InstallmentResponse from(DisbursementInstallment i) {
        return new InstallmentResponse(i.getId(), i.getApplicationId(), i.getInstallmentNo(),
                i.getPercentage(), i.getAmount(), i.getReleaseCondition(), i.getStatus(),
                i.getDueDate(), i.getPaidAt(), i.getPaymentReference(), i.isSimulated());
    }
}
