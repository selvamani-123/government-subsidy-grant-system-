package com.subsidy.platform.intake.controller;

import com.subsidy.platform.intake.dto.WorkflowHistoryResponse;
import com.subsidy.platform.intake.service.WorkflowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class WorkflowController {

    private final WorkflowService service;

    public WorkflowController(WorkflowService service) {
        this.service = service;
    }

    @GetMapping("/{id}/history")
    public List<WorkflowHistoryResponse> history(@PathVariable Long id) {
        return service.history(id);
    }
}