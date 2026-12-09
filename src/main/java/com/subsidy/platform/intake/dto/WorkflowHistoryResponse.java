package com.subsidy.platform.intake.dto;

import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.entity.WorkflowHistory;

import java.time.Instant;

public record WorkflowHistoryResponse(
        Long id,
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        Long changedBy,
        String comment,
        Instant changedAt
) {
    public static WorkflowHistoryResponse from(WorkflowHistory h) {
        return new WorkflowHistoryResponse(h.getId(), h.getFromStatus(), h.getToStatus(),
                h.getChangedBy(), h.getComment(), h.getChangedAt());
    }
}