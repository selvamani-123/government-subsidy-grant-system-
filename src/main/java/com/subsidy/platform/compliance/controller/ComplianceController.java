package com.subsidy.platform.compliance.controller;

import com.subsidy.platform.compliance.dto.SubmissionResponse;
import com.subsidy.platform.compliance.dto.SubmitProofRequest;
import com.subsidy.platform.compliance.dto.VerifyProofRequest;
import com.subsidy.platform.compliance.service.ComplianceService;
import com.subsidy.platform.disbursement.dto.InstallmentResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ComplianceController {

    private final ComplianceService service;

    public ComplianceController(ComplianceService service) {
        this.service = service;
    }

    @PostMapping("/api/installments/{id}/proof")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionResponse submit(@PathVariable Long id, @Valid @RequestBody SubmitProofRequest request) {
        return service.submit(id, request);
    }

    @PostMapping("/api/compliance/submissions/{id}/verify")
    public SubmissionResponse verify(@PathVariable Long id, @Valid @RequestBody VerifyProofRequest request) {
        return service.verify(id, request);
    }

    @PostMapping("/api/compliance/check-overdue")
    public List<InstallmentResponse> checkOverdue() {
        return service.suspendOverdue();
    }

    @GetMapping("/api/applications/{id}/submissions")
    public List<SubmissionResponse> submissions(@PathVariable Long id) {
        return service.list(id);
    }
}