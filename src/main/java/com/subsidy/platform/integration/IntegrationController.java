package com.subsidy.platform.integration;

import com.subsidy.platform.integration.IntegrationDtos.DisbursementLine;
import com.subsidy.platform.integration.IntegrationDtos.LookupRequest;
import com.subsidy.platform.integration.IntegrationDtos.LookupResponse;
import com.subsidy.platform.integration.IntegrationDtos.TreasuryStatusRequest;
import com.subsidy.platform.integration.IntegrationDtos.TreasuryStatusResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.List;

/** Machine-to-machine APIs. Protected by an API key, not by user login. */
@RestController
public class IntegrationController {

    private final IntegrationService service;
    private final byte[] apiKey;

    public IntegrationController(IntegrationService service,
                                 @Value("${app.integration.api-key:dev-integration-key-change-me}") String apiKey) {
        this.service = service;
        this.apiKey = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/api/integration/treasury/payment-status")
    public TreasuryStatusResponse treasuryStatus(@RequestHeader(value = "X-API-Key", required = false) String key,
                                                 @Valid @RequestBody TreasuryStatusRequest request) {
        auth(key);
        return service.treasuryStatus(request);
    }

    @GetMapping("/api/integration/schemes/{id}/disbursements")
    public List<DisbursementLine> disbursements(@RequestHeader(value = "X-API-Key", required = false) String key,
                                                @PathVariable Long id,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        auth(key);
        return service.disbursements(id, from, to);
    }

    @PostMapping("/api/integration/beneficiaries/lookup")
    public LookupResponse lookup(@RequestHeader(value = "X-API-Key", required = false) String key,
                                 @Valid @RequestBody LookupRequest request) {
        auth(key);
        return service.lookup(request.nationalId());
    }

    /** Constant-time comparison, so the key cannot be guessed by timing. */
    private void auth(String key) {
        if (key == null || !MessageDigest.isEqual(key.getBytes(StandardCharsets.UTF_8), apiKey)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or missing API key");
        }
    }
}