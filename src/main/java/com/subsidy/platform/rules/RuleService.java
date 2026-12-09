package com.subsidy.platform.rules;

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
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Turns form choices (field + condition + value) into scoring rules.
 * Admins never type expressions, so nothing unsafe can be stored.
 * Every publish creates a new version; old versions are never changed.
 */
@Service
public class RuleService {

    private static final Set<String> NUMBER_FIELDS = Set.of("annualIncome", "landAreaAcres", "amountRequested");
    private static final Set<String> CATEGORIES = Set.of("GENERAL", "OBC", "SC", "ST");
    private static final Set<String> CONDITIONS = Set.of("ON_APPROVAL", "ON_PROOF_VERIFIED", "ON_UTILIZATION_CERT");
    private static final Map<String, String> LABEL = Map.of(
            "annualIncome", "Annual family income",
            "landAreaAcres", "Land owned",
            "amountRequested", "Amount requested");
    private static final Map<String, String> SYMBOL = Map.of("LT", "<", "LTE", "<=", "GT", ">", "GTE", ">=");
    private static final Map<String, String> WORDS = Map.of(
            "LT", "is less than", "LTE", "is at most", "GT", "is more than", "GTE", "is at least");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private record Built(String name, String type, String expression, Integer maxPoints, String description) {
    }

    private final JdbcTemplate jdbc;
    private final ExpressionParser parser = new SpelExpressionParser();

    public RuleService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public RuleSetResponse get(Long schemeId, Integer version) {
        int current = currentVersion(schemeId, false);
        return load(schemeId, version == null ? current : version, current);
    }

    @Transactional
    public RuleSetResponse publish(Long schemeId, RuleSetRequest request) {
        int current = currentVersion(schemeId, true); // locks the scheme row

        // 1. Build and check every eligibility rule
        List<Built> built = new ArrayList<>();
        Set<String> names = new HashSet<>();
        int weightedTotal = 0;
        for (RuleSetRequest.CriterionInput c : request.criteria()) {
            Built b = build(c);
            if (!names.add(b.name().toLowerCase())) {
                throw bad("Two rules have the same name: " + b.name());
            }
            if (b.maxPoints() != null) {
                weightedTotal += b.maxPoints();
            }
            built.add(b);
        }
        if (weightedTotal != 100) {
            throw bad("Weighted points must add up to exactly 100 (now " + weightedTotal + ")");
        }

        // 2. Check the instalment plan
        BigDecimal percentTotal = BigDecimal.ZERO;
        for (int i = 0; i < request.instalments().size(); i++) {
            RuleSetRequest.InstalmentInput in = request.instalments().get(i);
            if (!CONDITIONS.contains(in.releaseCondition())) {
                throw bad("Unknown release condition: " + in.releaseCondition());
            }
            if (i > 0 && "ON_APPROVAL".equals(in.releaseCondition())) {
                throw bad("Only instalment 1 can be released on sanction");
            }
            percentTotal = percentTotal.add(in.percentage());
        }
        if (percentTotal.compareTo(HUNDRED) != 0) {
            throw bad("Instalments must add up to exactly 100% (now " + percentTotal.stripTrailingZeros().toPlainString() + "%)");
        }

        // 3. Save as a brand-new version
        Integer highest = jdbc.queryForObject(
                "SELECT GREATEST(COALESCE((SELECT MAX(scheme_version) FROM scheme_criterion WHERE scheme_id = ?), 0), "
                        + "COALESCE((SELECT MAX(scheme_version) FROM scheme_disburse_rule WHERE scheme_id = ?), 0))",
                Integer.class, schemeId, schemeId);
        int newVersion = Math.max(current, highest == null ? 0 : highest) + 1;

        for (Built b : built) {
            jdbc.update("INSERT INTO scheme_criterion (scheme_id, scheme_version, name, criterion_type, "
                            + "rule_expression, max_points, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    schemeId, newVersion, b.name(), b.type(), b.expression(), b.maxPoints(), b.description());
        }
        for (int i = 0; i < request.instalments().size(); i++) {
            RuleSetRequest.InstalmentInput in = request.instalments().get(i);
            jdbc.update("INSERT INTO scheme_disburse_rule (scheme_id, scheme_version, installment_no, "
                            + "percentage, release_condition) VALUES (?, ?, ?, ?, ?)",
                    schemeId, newVersion, i + 1, in.percentage(), in.releaseCondition());
        }
        jdbc.update("UPDATE scheme SET current_version = ? WHERE id = ?", newVersion, schemeId);

        return load(schemeId, newVersion, newVersion);
    }

    private Built build(RuleSetRequest.CriterionInput c) {
        String name = c.name().trim();
        String type = c.type().toUpperCase();
        String field = c.field();
        String op = c.operator() == null ? "" : c.operator().toUpperCase();
        boolean weighted = switch (type) {
            case "WEIGHTED" -> true;
            case "KNOCKOUT" -> false;
            default -> throw bad("Type must be KNOCKOUT or WEIGHTED for rule: " + name);
        };
        Integer points = null;
        if (weighted) {
            if (c.maxPoints() == null || c.maxPoints() < 1 || c.maxPoints() > 100) {
                throw bad("Points must be between 1 and 100 for rule: " + name);
            }
            points = c.maxPoints();
        }

        String expression;
        String description;

        if (NUMBER_FIELDS.contains(field)) {
            BigDecimal v = c.value();
            if (v == null || v.signum() < 0) {
                throw bad("Enter a value of 0 or more for rule: " + name);
            }
            String n = v.stripTrailingZeros().toPlainString();
            String shown = show(field, v);
            if (!weighted) {
                String sym = SYMBOL.get(op);
                if (sym == null) {
                    throw bad("Choose a condition for rule: " + name);
                }
                expression = "#" + field + " " + sym + " " + n;
                description = LABEL.get(field) + " " + WORDS.get(op) + " " + shown;
            } else {
                if (v.signum() == 0) {
                    throw bad("The value must be more than 0 for rule: " + name);
                }
                if ("LOWER_BETTER".equals(op)) {
                    expression = "#" + field + " >= " + n + " ? 0.0 : (" + n + " - #" + field + ") / " + n;
                    description = "More points the lower the " + LABEL.get(field).toLowerCase() + "; zero at " + shown;
                } else if ("HIGHER_BETTER".equals(op)) {
                    expression = "#" + field + " >= " + n + " ? 1.0 : #" + field + " / " + n;
                    description = "Full points at " + shown + " or more; proportional below";
                } else {
                    throw bad("Choose a condition for rule: " + name);
                }
            }
        } else if ("category".equals(field)) {
            List<String> cats = c.categories() == null ? List.of() : c.categories().stream().distinct().toList();
            if (cats.isEmpty() || !CATEGORIES.containsAll(cats)) {
                throw bad("Pick at least one valid category for rule: " + name);
            }
            String cond = cats.stream().map(x -> "#category == '" + x + "'").collect(Collectors.joining(" or "));
            expression = weighted ? "(" + cond + ") ? 1.0 : 0.0" : "(" + cond + ")";
            description = "Social category is " + String.join(" or ", cats);
        } else if ("firstTime".equals(field)) {
            expression = weighted ? "#firstTime ? 1.0 : 0.0" : "#firstTime";
            description = "Applicant has no earlier sanctioned application";
        } else {
            throw bad("Unknown field for rule: " + name);
        }

        testRun(expression, weighted, name);
        return new Built(name, type, expression, points, description);
    }

    /** Runs the rule once on sample data, so a broken rule can never be saved. */
    private void testRun(String expression, boolean weighted, String name) {
        EvaluationContext ctx = SimpleEvaluationContext.forReadOnlyDataBinding().build();
        ctx.setVariable("annualIncome", 120000.0);
        ctx.setVariable("landAreaAcres", 3.0);
        ctx.setVariable("amountRequested", 30000.0);
        ctx.setVariable("category", "SC");
        ctx.setVariable("firstTime", true);
        try {
            parser.parseExpression(expression).getValue(ctx, weighted ? Double.class : Boolean.class);
        } catch (RuntimeException e) {
            throw bad("Rule could not be built: " + name);
        }
    }

    private RuleSetResponse load(Long schemeId, int version, int current) {
        List<RuleSetResponse.CriterionView> criteria = jdbc.query(
                "SELECT id, name, criterion_type, max_points, description FROM scheme_criterion "
                        + "WHERE scheme_id = ? AND scheme_version = ? ORDER BY id",
                (rs, i) -> new RuleSetResponse.CriterionView(rs.getLong("id"), rs.getString("name"),
                        rs.getString("criterion_type"), rs.getObject("max_points", Integer.class),
                        rs.getString("description")),
                schemeId, version);
        List<RuleSetResponse.InstalmentView> instalments = jdbc.query(
                "SELECT installment_no, percentage, release_condition FROM scheme_disburse_rule "
                        + "WHERE scheme_id = ? AND scheme_version = ? ORDER BY installment_no",
                (rs, i) -> new RuleSetResponse.InstalmentView(rs.getInt("installment_no"),
                        rs.getBigDecimal("percentage"), rs.getString("release_condition")),
                schemeId, version);
        List<Integer> versions = jdbc.queryForList(
                "SELECT DISTINCT scheme_version FROM scheme_criterion WHERE scheme_id = ? "
                        + "UNION SELECT ? ORDER BY 1",
                Integer.class, schemeId, current);
        Long apps = jdbc.queryForObject(
                "SELECT COUNT(*) FROM application WHERE scheme_id = ? AND scheme_version = ?",
                Long.class, schemeId, version);
        return new RuleSetResponse(schemeId, version, current, versions, apps == null ? 0 : apps, criteria, instalments);
    }

    private int currentVersion(Long schemeId, boolean lock) {
        List<Integer> v = jdbc.queryForList(
                "SELECT current_version FROM scheme WHERE id = ?" + (lock ? " FOR UPDATE" : ""), Integer.class, schemeId);
        if (v.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + schemeId);
        }
        return v.get(0);
    }

    private static String show(String field, BigDecimal v) {
        if ("landAreaAcres".equals(field)) {
            return v.stripTrailingZeros().toPlainString() + " acres";
        }
        NumberFormat f = NumberFormat.getInstance(Locale.forLanguageTag("en-IN"));
        f.setMaximumFractionDigits(0);
        return "₹" + f.format(v);
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}