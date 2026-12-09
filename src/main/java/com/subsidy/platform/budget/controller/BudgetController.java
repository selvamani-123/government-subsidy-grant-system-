package com.subsidy.platform.budget.controller;

import com.subsidy.platform.budget.dto.AllocateBudgetRequest;
import com.subsidy.platform.budget.dto.BudgetResponse;
import com.subsidy.platform.budget.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/schemes/{schemeId}/budgets")
public class BudgetController {

    private final BudgetService service;

    public BudgetController(BudgetService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetResponse allocate(@PathVariable Long schemeId,
                                   @Valid @RequestBody AllocateBudgetRequest request) {
        return service.allocate(schemeId, request);
    }

    @GetMapping
    public List<BudgetResponse> list(@PathVariable Long schemeId) {
        return service.list(schemeId);
    }
}