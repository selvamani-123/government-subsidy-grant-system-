package com.subsidy.platform.rules;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SchemeLifecycleController {

    private final SchemeLifecycleService service;

    public SchemeLifecycleController(SchemeLifecycleService service) {
        this.service = service;
    }

    @GetMapping("/api/schemes/{id}/readiness")
    public ReadinessResponse readiness(@PathVariable Long id) {
        return service.readiness(id);
    }

    /** Admin only (POST /api/schemes/** is admin-only in SecurityConfig). */
    @PostMapping("/api/schemes/{id}/lifecycle")
    public ReadinessResponse change(@PathVariable Long id, @Valid @RequestBody LifecycleRequest request) {
        return service.change(id, request);
    }
}