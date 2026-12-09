package com.subsidy.platform.document;

import java.time.Instant;

public record DocumentResponse(
        Long id,
        Long applicationId,
        String docType,
        String originalName,
        String contentType,
        long sizeBytes,
        String sha256,
        Long uploadedBy,
        Instant uploadedAt
) {
}