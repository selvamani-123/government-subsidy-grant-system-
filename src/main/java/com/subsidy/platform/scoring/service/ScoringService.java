package com.subsidy.platform.scoring.service;

import com.subsidy.platform.intake.entity.Application;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.entity.Beneficiary;
import com.subsidy.platform.intake.repository.ApplicationRepository;
import com.subsidy.platform.intake.repository.BeneficiaryRepository;
import com.subsidy.platform.intake.service.WorkflowService;
import com.subsidy.platform.scoring.dto.AssessmentResponse;
import com.subsidy.platform.scoring.entity.AssessmentRouting;
import com.subsidy.platform.scoring.entity.CriterionResult;
import com.subsidy.platform.scoring.entity.EligibilityAssessment;
import com.subsidy.platform.scoring.repository.CriterionResultRepository;
import com.subsidy.platform.scoring.repository.EligibilityAssessmentRepository;
import com.subsidy.platform.verification.service.VerificationService;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class ScoringService {

    private static final BigDecimal FAST_TRACK_MIN = new BigDecimal("75");
    private static final BigDecimal MAX_SCORE = new BigDecimal("100");

    private final ApplicationRepository applicationRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final EligibilityAssessmentRepository assessmentRepository;
    private final CriterionResultRepository resultRepository;
    private final JdbcTemplate jdbcTemplate;
    private final WorkflowService workflowService;
    private final VerificationService verificationService;
    private final ExpressionParser parser = new SpelExpressionParser();

    public ScoringService(ApplicationRepository applicationRepository,
                          BeneficiaryRepository beneficiaryRepository,
                          EligibilityAssessmentRepository assessmentRepository,
                          CriterionResultRepository resultRepository,
                          JdbcTemplate jdbcTemplate,
                          WorkflowService workflowService,
                          VerificationService verificationService) {
        this.applicationRepository = applicationRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.assessmentRepository = assessmentRepository;
        this.resultRepository = resultRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.workflowService = workflowService;
        this.verificationService = verificationService;
    }

    private record Criterion(Long id, String name, String type, String rule, Integer maxPoints) {
    }

    private record Pending(Criterion criterion, Boolean passed, BigDecimal points, String detail) {
    }

    @Transactional
    public AssessmentResponse score(Long applicationId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Application not found: " + applicationId));

        if (app.getStatus() != ApplicationStatus.SUBMITTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only SUBMITTED applications can be scored (status: " + app.getStatus() + ")");
        }

        Beneficiary b = beneficiaryRepository.findById(app.getBeneficiaryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Beneficiary not found: " + app.getBeneficiaryId()));

        List<Criterion> criteria = loadCriteria(app.getSchemeId(), app.getSchemeVersion());
        if (criteria.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This scheme version has no eligibility rules");
        }

        EvaluationContext ctx = SimpleEvaluationContext.forReadOnlyDataBinding().build();
        ctx.setVariable("annualIncome", b.getAnnualIncome().doubleValue());
        ctx.setVariable("landAreaAcres",
                app.getLandAreaAcres() == null ? 0.0 : app.getLandAreaAcres().doubleValue());
        ctx.setVariable("category", b.getCategory().name());
        ctx.setVariable("firstTime", isFirstTime(b.getId(), app.getId()));
        ctx.setVariable("amountRequested", app.getAmountRequested().doubleValue());

        List<Pending> pending = new ArrayList<>();
        boolean knockoutPassed = true;

        for (Criterion c : criteria) {
            if (!"KNOCKOUT".equals(c.type())) {
                continue;
            }
            boolean ok = evalBoolean(c, ctx);
            if (!ok) {
                knockoutPassed = false;
            }
            pending.add(new Pending(c, ok, null, ok ? "Passed" : "Failed"));
        }

        BigDecimal total = BigDecimal.ZERO;
        if (knockoutPassed) {
            for (Criterion c : criteria) {
                if (!"WEIGHTED".equals(c.type())) {
                    continue;
                }
                double fraction = evalFraction(c, ctx);
                BigDecimal points = BigDecimal.valueOf(fraction * c.maxPoints())
                        .setScale(2, RoundingMode.HALF_UP);
                total = total.add(points);
                pending.add(new Pending(c, null, points,
                        "Scored " + points + " of " + c.maxPoints()));
            }
        }
        total = total.min(MAX_SCORE).setScale(2, RoundingMode.HALF_UP);

        AssessmentRouting routing;
        if (!knockoutPassed) {
            routing = AssessmentRouting.AUTO_REJECTED;
        } else if (total.compareTo(FAST_TRACK_MIN) >= 0) {
            routing = AssessmentRouting.FAST_TRACK;
        } else {
            routing = AssessmentRouting.FULL_FIELD_VISIT;
        }

        EligibilityAssessment assessment = assessmentRepository.save(
                new EligibilityAssessment(app.getId(), app.getSchemeVersion(),
                        knockoutPassed, total, routing));

        List<CriterionResult> results = new ArrayList<>();
        for (Pending p : pending) {
            results.add(new CriterionResult(assessment.getId(), p.criterion().id(),
                    p.criterion().name(), p.criterion().type(), p.passed(), p.points(),
                    p.criterion().maxPoints(), p.detail()));
        }
        List<CriterionResult> savedResults = resultRepository.saveAll(results);

        if (knockoutPassed) {
            app.setStatus(ApplicationStatus.ELIGIBILITY_SCORED);
            applicationRepository.save(app);
            workflowService.record(app.getId(), ApplicationStatus.SUBMITTED,
                    ApplicationStatus.ELIGIBILITY_SCORED, null,
                    "Scored " + total + " - " + routing);
            verificationService.routeToFieldVerification(app, routing);
        } else {
            app.setStatus(ApplicationStatus.REJECTED);
            applicationRepository.save(app);
            workflowService.record(app.getId(), ApplicationStatus.SUBMITTED,
                    ApplicationStatus.REJECTED, null,
                    "Auto-rejected: a knockout rule failed");
        }

        return AssessmentResponse.from(assessment, savedResults);
    }

    @Transactional(readOnly = true)
    public AssessmentResponse findLatest(Long applicationId) {
        EligibilityAssessment a = assessmentRepository
                .findFirstByApplicationIdOrderByAssessedAtDesc(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No assessment found for application: " + applicationId));
        return AssessmentResponse.from(a, resultRepository.findByAssessmentIdOrderById(a.getId()));
    }

    private List<Criterion> loadCriteria(Long schemeId, Integer version) {
        return jdbcTemplate.query(
                "SELECT id, name, criterion_type, rule_expression, max_points "
                        + "FROM scheme_criterion WHERE scheme_id = ? AND scheme_version = ? ORDER BY id",
                (rs, rowNum) -> new Criterion(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("criterion_type"),
                        rs.getString("rule_expression"),
                        (Integer) rs.getObject("max_points")),
                schemeId, version);
    }

    private boolean isFirstTime(Long beneficiaryId, Long applicationId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM application "
                        + "WHERE beneficiary_id = ? AND status = 'APPROVED' AND id <> ?",
                Integer.class, beneficiaryId, applicationId);
        return count == null || count == 0;
    }

    private boolean evalBoolean(Criterion c, EvaluationContext ctx) {
        try {
            Boolean value = parser.parseExpression(c.rule()).getValue(ctx, Boolean.class);
            return Boolean.TRUE.equals(value);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Rule could not be evaluated: " + c.name());
        }
    }

    private double evalFraction(Criterion c, EvaluationContext ctx) {
        try {
            Double value = parser.parseExpression(c.rule()).getValue(ctx, Double.class);
            if (value == null) {
                return 0.0;
            }
            return Math.max(0.0, Math.min(1.0, value));
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Rule could not be evaluated: " + c.name());
        }
    }
}