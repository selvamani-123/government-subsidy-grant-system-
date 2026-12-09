package com.subsidy.platform.tracking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TrackRequest(
        @NotBlank @Size(max = 30) String applicationNumber,
        @NotBlank @Pattern(regexp = "\\d{10}", message = "Mobile number must be 10 digits") String mobile
) {
}