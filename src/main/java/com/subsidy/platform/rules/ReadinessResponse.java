package com.subsidy.platform.rules;

import java.util.List;

public record ReadinessResponse(
        Long schemeId,
        String status,
        int currentVersion,
        boolean ready,
        List<Check> checks
) {
    public record Check(String label, boolean passed, String detail) {
    }
}