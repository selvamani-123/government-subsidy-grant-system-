package com.subsidy.platform.scheme.dto;

import com.subsidy.platform.scheme.entity.Scheme;
import com.subsidy.platform.scheme.entity.SchemeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SchemeResponse(
        Long id,
        String code,
        String name,
        String description,
        int currentVersion,
        SchemeStatus status,
        BigDecimal totalBudget,
        BigDecimal minGrantAmount,
        BigDecimal maxGrantAmount,
        LocalDate startDate,
        LocalDate endDate) {

    public static SchemeResponse from(Scheme s) {
        return new SchemeResponse(s.getId(), s.getCode(), s.getName(), s.getDescription(),
                s.getCurrentVersion(), s.getStatus(), s.getTotalBudget(), s.getMinGrantAmount(),
                s.getMaxGrantAmount(), s.getStartDate(), s.getEndDate());
    }
}