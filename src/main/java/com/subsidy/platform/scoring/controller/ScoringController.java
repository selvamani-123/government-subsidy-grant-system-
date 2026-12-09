package com.subsidy.platform.scoring.controller;

import com.subsidy.platform.scoring.dto.AssessmentResponse;
import com.subsidy.platform.scoring.service.ScoringService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ScoringController {

    private final ScoringService service;

    public ScoringController(ScoringService service) {
        this.service = service;
    }

    @PostMapping("/{id}/score")
    @ResponseStatus(HttpStatus.CREATED)
    public AssessmentResponse score(@PathVariable Long id) {
        return service.score(id);
    }

    @GetMapping("/{id}/assessment")
    public AssessmentResponse assessment(@PathVariable Long id) {
        return service.findLatest(id);
    }
}