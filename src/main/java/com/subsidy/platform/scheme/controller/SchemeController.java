package com.subsidy.platform.scheme.controller;

import com.subsidy.platform.scheme.dto.CreateSchemeRequest;
import com.subsidy.platform.scheme.dto.SchemeResponse;
import com.subsidy.platform.scheme.service.SchemeService;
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
@RequestMapping("/api/schemes")
public class SchemeController {

    private final SchemeService service;

    public SchemeController(SchemeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SchemeResponse create(@Valid @RequestBody CreateSchemeRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<SchemeResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public SchemeResponse get(@PathVariable Long id) {
        return service.findById(id);
    }
}