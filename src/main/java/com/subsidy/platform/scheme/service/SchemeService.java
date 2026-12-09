package com.subsidy.platform.scheme.service;

import com.subsidy.platform.scheme.dto.CreateSchemeRequest;
import com.subsidy.platform.scheme.dto.SchemeResponse;
import com.subsidy.platform.scheme.entity.Scheme;
import com.subsidy.platform.scheme.repository.SchemeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SchemeService {

    private final SchemeRepository repository;

    public SchemeService(SchemeRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SchemeResponse create(CreateSchemeRequest request) {
        String code = request.code().trim().toUpperCase();

        if (repository.existsByCode(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A scheme with code " + code + " already exists");
        }
        if (request.minGrantAmount().compareTo(request.maxGrantAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Minimum grant cannot be more than maximum grant");
        }
        if (request.endDate().isBefore(request.startDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "End date cannot be before start date");
        }

        Scheme scheme = new Scheme(code, request.name().trim(), request.description(),
                request.totalBudget(), request.minGrantAmount(), request.maxGrantAmount(),
                request.startDate(), request.endDate());
        return SchemeResponse.from(repository.save(scheme));
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> findAll() {
        return repository.findAll().stream().map(SchemeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SchemeResponse findById(Long id) {
        return repository.findById(id)
                .map(SchemeResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Scheme not found: " + id));
    }
}