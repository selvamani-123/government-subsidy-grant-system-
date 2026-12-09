package com.subsidy.platform.intake.dto;

import com.subsidy.platform.intake.entity.BeneficiaryCategory;
import com.subsidy.platform.intake.entity.Gender;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateBeneficiaryRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotNull @Past LocalDate dateOfBirth,
        @NotNull Gender gender,
        @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "phone must be 10 digits") String phone,
        @Email @Size(max = 150) String email,
        @NotBlank @Pattern(regexp = "^[0-9]{12}$", message = "nationalId must be 12 digits") String nationalId,
        @NotBlank @Size(max = 255) String addressLine,
        @NotNull Long districtId,
        @NotNull BeneficiaryCategory category,
        @NotNull @DecimalMin("0.00") BigDecimal annualIncome
) {
}