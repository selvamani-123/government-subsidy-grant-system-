package com.subsidy.platform.intake.service;

import com.subsidy.platform.intake.dto.ApplicationResponse;
import com.subsidy.platform.intake.dto.CreateApplicationRequest;
import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.entity.Beneficiary;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.repository.BeneficiaryRepository;
import com.subsidy.platform.security.CurrentUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ApplicationService {

    private final ApplicationRepository repository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final JdbcTemplate jdbcTemplate;
    private final WorkflowService workflowService;
    private final CurrentUser currentUser;

    public ApplicationService(ApplicationRepository repository,
                              BeneficiaryRepository beneficiaryRepository,
                              JdbcTemplate jdbcTemplate,
                              WorkflowService workflowService,
                              CurrentUser currentUser) {
        this.repository = repository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.workflowService = workflowService;
        this.currentUser = currentUser;
    }

    private record SchemeInfo(String status, int version, BigDecimal minGrant,
                              BigDecimal maxGrant, LocalDate startDate, LocalDate endDate) {
    }

    @Transactional
    public ApplicationResponse create(CreateApplicationRequest request) {
        Beneficiary beneficiary = beneficiaryRepository.findById(request.beneficiaryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Beneficiary not found: " + request.beneficiaryId()));

        if (currentUser.hasRole("BENEFICIARY")) {
            currentUser.checkBeneficiary(beneficiary.getId());
        }
        currentUser.checkDistrict(beneficiary.getDistrictId());

        SchemeInfo scheme = findScheme(request.schemeId());

        if (!"ACTIVE".equals(scheme.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Scheme is not open for applications (status: " + scheme.status() + ")");
        }

        LocalDate today = LocalDate.now();
        if (today.isBefore(scheme.startDate()) || today.isAfter(scheme.endDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Scheme is outside its start and end dates");
        }

        if (request.amountRequested().compareTo(scheme.minGrant()) < 0
                || request.amountRequested().compareTo(scheme.maxGrant()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Amount must be between " + scheme.minGrant() + " and " + scheme.maxGrant());
        }

        if (repository.existsByBeneficiaryIdAndSchemeIdAndStatusNot(
                request.beneficiaryId(), request.schemeId(), ApplicationStatus.REJECTED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This beneficiary already has an active application for this scheme");
        }

        Application a = new Application();
        a.setApplicationNumber("APP-" + today.getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        a.setBeneficiaryId(beneficiary.getId());
        a.setSchemeId(request.schemeId());
        a.setSchemeVersion(scheme.version());
        a.setDistrictId(beneficiary.getDistrictId());
        a.setStatus(ApplicationStatus.SUBMITTED);
        a.setAmountRequested(request.amountRequested());
        a.setLandAreaAcres(request.landAreaAcres());
        a.setSubmittedAt(Instant.now());

        try {
            Application saved = repository.saveAndFlush(a);
            workflowService.record(saved.getId(), null, ApplicationStatus.SUBMITTED,
                    null, "Application submitted");
            return ApplicationResponse.from(saved);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This beneficiary already has an active application for this scheme");
        }
    }

    /** District users see only their district; state-level users see everything. Beneficiaries see only their own. */
    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll() {
        if (currentUser.hasRole("BENEFICIARY")) {
            Long myBeneficiaryId = currentUser.beneficiaryId();
            if (myBeneficiaryId == null && currentUser.id() != null) {
                List<Long> bIds = jdbcTemplate.queryForList("SELECT id FROM beneficiary WHERE user_id = ?", Long.class, currentUser.id());
                if (!bIds.isEmpty()) {
                    myBeneficiaryId = bIds.get(0);
                }
            }
            final Long targetBenId = myBeneficiaryId;
            return repository.findAll().stream()
                    .filter(a -> targetBenId != null && targetBenId.equals(a.getBeneficiaryId()))
                    .sorted(Comparator.comparing(Application::getId))
                    .map(ApplicationResponse::from)
                    .toList();
        }

        Long myDistrict = currentUser.districtId();
        return repository.findAll().stream()
                .filter(a -> myDistrict == null || myDistrict.equals(a.getDistrictId()))
                .sorted(Comparator.comparing(Application::getId))
                .map(ApplicationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse findById(Long id) {
        Application app = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + id));
        if (currentUser.hasRole("BENEFICIARY")) {
            currentUser.checkBeneficiary(app.getBeneficiaryId());
        }
        currentUser.checkDistrict(app.getDistrictId());
        return ApplicationResponse.from(app);
    }

    private SchemeInfo findScheme(Long schemeId) {
        List<SchemeInfo> found = jdbcTemplate.query(
                "SELECT status, current_version, min_grant_amount, max_grant_amount, "
                        + "start_date, end_date FROM scheme WHERE id = ?",
                (rs, rowNum) -> new SchemeInfo(
                        rs.getString("status"),
                        rs.getInt("current_version"),
                        rs.getBigDecimal("min_grant_amount"),
                        rs.getBigDecimal("max_grant_amount"),
                        rs.getDate("start_date").toLocalDate(),
                        rs.getDate("end_date").toLocalDate()),
                schemeId);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + schemeId);
        }
        return found.get(0);
    }
}