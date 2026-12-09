package com.subsidy.platform.security;

import java.time.Instant;
import java.util.List;

public record LoginResponse(
        String token,
        String tokenType,
        Instant expiresAt,
        Long userId,
        String username,
        String fullName,
        Long districtId,
        List<String> roles
) {
}