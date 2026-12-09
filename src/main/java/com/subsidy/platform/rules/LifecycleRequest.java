package com.subsidy.platform.rules;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LifecycleRequest(
        @NotBlank @Pattern(regexp = "ACTIVATE|CLOSE", message = "Action must be ACTIVATE or CLOSE") String action
) {
}