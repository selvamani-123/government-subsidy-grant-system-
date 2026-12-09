package com.subsidy.platform.verification.dto;

import com.subsidy.platform.verification.entity.TaskPriority;
import com.subsidy.platform.verification.entity.TaskStatus;
import com.subsidy.platform.verification.entity.VerificationTask;

import java.time.Instant;
import java.time.LocalDate;

public record VerificationTaskResponse(
        Long id,
        Long applicationId,
        Long districtId,
        Long officerId,
        TaskPriority priority,
        TaskStatus status,
        LocalDate dueDate,
        boolean overdue,
        Instant createdAt,
        Instant completedAt
) {
    public static VerificationTaskResponse from(VerificationTask t) {
        boolean overdue = t.getStatus() == TaskStatus.PENDING
                && t.getDueDate().isBefore(LocalDate.now());
        return new VerificationTaskResponse(t.getId(), t.getApplicationId(), t.getDistrictId(),
                t.getOfficerId(), t.getPriority(), t.getStatus(), t.getDueDate(), overdue,
                t.getCreatedAt(), t.getCompletedAt());
    }
}