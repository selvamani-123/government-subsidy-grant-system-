package com.subsidy.platform.intake.dto;

import com.subsidy.platform.intake.entity.Beneficiary;
import com.subsidy.platform.intake.entity.BeneficiaryCategory;
import com.subsidy.platform.intake.entity.Gender;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BeneficiaryResponse(
        Long id,
        String fullName,
        LocalDate dateOfBirth,
        Gender gender,
        String phone,
        String email,
        String maskedNationalId,
        String addressLine,
        Long districtId,
        BeneficiaryCategory category,
        BigDecimal annualIncome,
        Instant createdAt
) {
    public static BeneficiaryResponse from(Beneficiary b) {
        return new BeneficiaryResponse(
                b.getId(),
                b.getFullName(),
                b.getDateOfBirth(),
                b.getGender(),
                b.getPhone(),
                b.getEmail(),
                "XXXXXXXX" + b.getNationalIdLast4(),
                b.getAddressLine(),
                b.getDistrictId(),
                b.getCategory(),
                b.getAnnualIncome(),
                b.getCreatedAt()
        );
    }
}