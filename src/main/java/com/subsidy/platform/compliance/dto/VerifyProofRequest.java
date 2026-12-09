package com.subsidy.platform.compliance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerifyProofRequest(
        @NotNull Boolean accepted,
        @NotBlank @Size(max = 400) String comment
) {
}