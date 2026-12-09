package com.subsidy.platform.disbursement.service;

import com.subsidy.platform.budget.service.BudgetService;
import com.subsidy.platform.disbursement.dto.InstallmentResponse;
import com.subsidy.platform.disbursement.entity.DisbursementInstallment;
import com.subsidy.platform.disbursement.entity.InstallmentStatus;
import com.subsidy.platform.disbursement.entity.ReleaseCondition;
import com.subsidy.platform.disbursement.repository.DisbursementInstallmentRepository;
import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.service.WorkflowService;
import com.subsidy.platform.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DisbursementService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int PROOF_DEADLINE_DAYS = 30;

    private record Rule(int installmentNo, BigDecimal percentage, ReleaseCondition condition) {
    }

    private final DisbursementInstallmentRepository repository;
    private final ApplicationRepository applicationRepository;
    private final JdbcTemplate jdbc;
    private final BudgetService budgetService;
    private final WorkflowService workflowService;
    private final CurrentUser currentUser;
    private final String treasuryMode;
    private final boolean simulationEnabled;

    public DisbursementService(DisbursementInstallmentRepository repository,
                               ApplicationRepository applicationRepository,
                               JdbcTemplate jdbc,
                               BudgetService budgetService,
                               WorkflowService workflowService,
                               CurrentUser currentUser,
                               @org.springframework.beans.factory.annotation.Value("${treasury.mode:SIMULATED}") String treasuryMode,
                               @org.springframework.beans.factory.annotation.Value("${treasury.simulation.enabled:true}") boolean simulationEnabled) {
        this.repository = repository;
        this.applicationRepository = applicationRepository;
        this.jdbc = jdbc;
        this.budgetService = budgetService;
        this.workflowService = workflowService;
        this.currentUser = currentUser;
        this.treasuryMode = treasuryMode;
        this.simulationEnabled = simulationEnabled;
    }

    /** Builds the installment plan from the scheme's disbursement rules. Called when Finance approves. */
    @Transactional
    public List<InstallmentResponse> createSchedule(Application app) {
        if (repository.existsByApplicationId(app.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A payment plan already exists for application " + app.getId());
        }

        List<Rule> rules = jdbc.query(
                "SELECT installment_no, percentage, release_condition FROM scheme_disburse_rule "
                        + "WHERE scheme_id = ? AND scheme_version = ? ORDER BY installment_no",
                (rs, i) -> new Rule(rs.getInt("installment_no"), rs.getBigDecimal("percentage"),
                        ReleaseCondition.valueOf(rs.getString("release_condition"))),
                app.getSchemeId(), app.getSchemeVersion());

        if (rules.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Scheme has no disbursement rules, so no payment plan can be made");
        }

        BigDecimal totalPercent = rules.stream().map(Rule::percentage)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalPercent.compareTo(HUNDRED) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Scheme disbursement rules add up to " + totalPercent + "%, not 100%");
        }

        BigDecimal total = app.getAmountRequested();
        BigDecimal planned = BigDecimal.ZERO;
        List<InstallmentResponse> result = new ArrayList<>();

        for (int i = 0; i < rules.size(); i++) {
            Rule rule = rules.get(i);
            boolean last = (i == rules.size() - 1);

            // The last installment takes the remainder, so the total is always exact
            BigDecimal amount = last
                    ? total.subtract(planned)
                    : total.multiply(rule.percentage()).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            planned = planned.add(amount);

            InstallmentStatus status = (rule.condition() == ReleaseCondition.ON_APPROVAL)
                    ? InstallmentStatus.READY
                    : InstallmentStatus.PLANNED;

            DisbursementInstallment inst = new DisbursementInstallment(app.getId(),
                    rule.installmentNo(), rule.percentage(), amount, rule.condition(), status);
            if (status == InstallmentStatus.READY) {
                inst.setDueDate(LocalDate.now());
            }
            result.add(InstallmentResponse.from(repository.save(inst)));
        }
        return result;
    }

    /** Pays one READY installment through the (mock) treasury. Committed -> Disbursed. */
    @Transactional
    public InstallmentResponse pay(Long installmentId) {
        DisbursementInstallment inst = repository.findById(installmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Installment not found: " + installmentId));

        Application app = applicationRepository.findById(inst.getApplicationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + inst.getApplicationId()));
        currentUser.checkDistrict(app.getDistrictId());

        if (inst.getStatus() != InstallmentStatus.READY) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Installment is not ready to be paid (status: " + inst.getStatus() + ")");
        }
        if (app.getStatus() != ApplicationStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Application is not approved (status: " + app.getStatus() + ")");
        }

        if (!"SIMULATED".equalsIgnoreCase(treasuryMode) && !simulationEnabled) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Real treasury integration is not configured or offline");
        }

        budgetService.disburse(app.getSchemeId(), app.getDistrictId(), inst.getAmount());

        boolean isSimulated = "SIMULATED".equalsIgnoreCase(treasuryMode);
        String reference = mockTreasuryReference();
        inst.setSimulated(isSimulated);
        inst.setStatus(InstallmentStatus.PAID);
        inst.setPaidAt(Instant.now());
        inst.setPaymentReference(reference);
        repository.save(inst);

        // The next installment's proof deadline starts now
        int nextNo = inst.getInstallmentNo() + 1;
        repository.findByApplicationIdOrderByInstallmentNoAsc(app.getId()).stream()
                .filter(n -> n.getInstallmentNo() == nextNo && n.getDueDate() == null)
                .findFirst()
                .ifPresent(next -> {
                    next.setDueDate(LocalDate.now().plusDays(PROOF_DEADLINE_DAYS));
                    repository.save(next);
                });

        workflowService.record(app.getId(), app.getStatus(), app.getStatus(), null,
                "Installment " + inst.getInstallmentNo() + " paid: " + inst.getAmount()
                        + " (treasury ref " + reference + ")");

        return InstallmentResponse.from(inst);
    }

    @Transactional(readOnly = true)
    public List<InstallmentResponse> list(Long applicationId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + applicationId));
        currentUser.checkDistrict(app.getDistrictId());
        return repository.findByApplicationIdOrderByInstallmentNoAsc(applicationId)
                .stream().map(InstallmentResponse::from).toList();
    }

    /** Stands in for the real treasury API until we integrate one. */
    private String mockTreasuryReference() {
        return "TRSY-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}