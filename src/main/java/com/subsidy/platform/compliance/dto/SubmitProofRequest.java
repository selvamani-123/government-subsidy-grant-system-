package com.subsidy.platform.compliance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitProofRequest(
        @NotBlank @Size(max = 1000) String description,
        @NotBlank @Size(max = 255) String documentRef
) {
}