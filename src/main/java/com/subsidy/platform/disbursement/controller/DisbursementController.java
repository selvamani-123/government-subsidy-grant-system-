package com.subsidy.platform.disbursement.controller;

import com.subsidy.platform.disbursement.dto.InstallmentResponse;
import com.subsidy.platform.disbursement.service.DisbursementService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DisbursementController {

    private final DisbursementService service;

    public DisbursementController(DisbursementService service) {
        this.service = service;
    }

    @GetMapping("/api/applications/{id}/installments")
    public List<InstallmentResponse> installments(@PathVariable Long id) {
        return service.list(id);
    }

    @PostMapping("/api/installments/{id}/pay")
    public InstallmentResponse pay(@PathVariable Long id) {
        return service.pay(id);
    }
}