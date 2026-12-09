package com.subsidy.platform.analytics.controller;

import com.subsidy.platform.analytics.dto.SchemeAnalyticsResponse;
import com.subsidy.platform.analytics.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AnalyticsController {

    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/api/analytics/schemes/{schemeId}")
    public SchemeAnalyticsResponse schemeSummary(@PathVariable Long schemeId) {
        return service.schemeSummary(schemeId);
    }
}