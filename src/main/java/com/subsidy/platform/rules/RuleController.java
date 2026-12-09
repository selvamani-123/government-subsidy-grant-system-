package com.subsidy.platform.rules;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RuleController {

    private final RuleService service;

    public RuleController(RuleService service) {
        this.service = service;
    }

    /** Any logged-in user can read the rules (so scoring is transparent). */
    @GetMapping("/api/schemes/{id}/rules")
    public RuleSetResponse rules(@PathVariable Long id, @RequestParam(required = false) Integer version) {
        return service.get(id, version);
    }

    /** Only the administrator can publish (already enforced by POST /api/schemes/** in SecurityConfig). */
    @PostMapping("/api/schemes/{id}/rules")
    @ResponseStatus(HttpStatus.CREATED)
    public RuleSetResponse publish(@PathVariable Long id, @Valid @RequestBody RuleSetRequest request) {
        return service.publish(id, request);
    }
}