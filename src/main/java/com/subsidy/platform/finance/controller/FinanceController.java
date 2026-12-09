package com.subsidy.platform.finance.controller;

import com.subsidy.platform.finance.dto.FinanceDecisionRequest;
import com.subsidy.platform.finance.dto.FinanceDecisionResponse;
import com.subsidy.platform.finance.service.FinanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class FinanceController {

    private final FinanceService service;

    public FinanceController(FinanceService service) {
        this.service = service;
    }

    @PostMapping("/{id}/finance-decision")
    @ResponseStatus(HttpStatus.CREATED)
    public FinanceDecisionResponse decide(@PathVariable Long id,
                                          @Valid @RequestBody FinanceDecisionRequest request) {
        return service.decide(id, request);
    }
}