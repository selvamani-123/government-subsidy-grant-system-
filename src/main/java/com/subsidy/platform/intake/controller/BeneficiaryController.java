package com.subsidy.platform.intake.controller;

import com.subsidy.platform.intake.dto.BeneficiaryResponse;
import com.subsidy.platform.intake.dto.CreateBeneficiaryRequest;
import com.subsidy.platform.intake.service.BeneficiaryService;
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
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService service;

    public BeneficiaryController(BeneficiaryService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BeneficiaryResponse create(@Valid @RequestBody CreateBeneficiaryRequest request) {
        return service.create(request);
    }

    @GetMapping("/me")
    public BeneficiaryResponse getMyProfile() {
        return service.findMyProfile();
    }

    @GetMapping
    public List<BeneficiaryResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public BeneficiaryResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }
}
