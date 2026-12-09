package com.subsidy.platform.verification.controller;

import com.subsidy.platform.verification.dto.CreateVerificationReportRequest;
import com.subsidy.platform.verification.dto.VerificationReportResponse;
import com.subsidy.platform.verification.dto.VerificationTaskResponse;
import com.subsidy.platform.verification.entity.TaskStatus;
import com.subsidy.platform.verification.service.VerificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class VerificationController {

    private final VerificationService service;

    public VerificationController(VerificationService service) {
        this.service = service;
    }

    @GetMapping("/verification/tasks")
    public List<VerificationTaskResponse> tasks(
            @RequestParam(defaultValue = "PENDING") TaskStatus status) {
        return service.listTasks(status);
    }

    @PostMapping("/verification/tasks/{id}/report")
    @ResponseStatus(HttpStatus.CREATED)
    public VerificationReportResponse submitReport(@PathVariable Long id,
                                                   @Valid @RequestBody CreateVerificationReportRequest request) {
        return service.submitReport(id, request);
    }

    @GetMapping("/applications/{id}/verification-report")
    public VerificationReportResponse report(@PathVariable Long id) {
        return service.findReport(id);
    }
}