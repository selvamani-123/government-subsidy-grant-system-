package com.subsidy.platform.rules;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** A scheme can go live only when everything it needs is in place. */
@Service
public class SchemeLifecycleService {

    private final JdbcTemplate jdbc;

    public SchemeLifecycleService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public ReadinessResponse readiness(Long schemeId) {
        return check(schemeId, false);
    }

    @Transactional
    public ReadinessResponse change(Long schemeId, LifecycleRequest request) {
        ReadinessResponse r = check(schemeId, true); // locks the scheme row
        if ("ACTIVATE".equals(request.action())) {
            if (!"DRAFT".equals(r.status())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Only a DRAFT scheme can be activated (status: " + r.status() + ")");
            }
            if (!r.ready()) {
                String failed = r.checks().stream().filter(c -> !c.passed())
                        .map(ReadinessResponse.Check::label).collect(Collectors.joining("; "));
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Scheme is not ready: " + failed);
            }
            jdbc.update("UPDATE scheme SET status = 'ACTIVE' WHERE id = ?", schemeId);
        } else {
            if (!"ACTIVE".equals(r.status())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Only an ACTIVE scheme can be closed (status: " + r.status() + ")");
            }
            // Closing stops new applications; applications already in the pipeline continue
            jdbc.update("UPDATE scheme SET status = 'CLOSED' WHERE id = ?", schemeId);
        }
        return check(schemeId, false);
    }

    private ReadinessResponse check(Long schemeId, boolean lock) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT status, current_version, end_date FROM scheme WHERE id = ?" + (lock ? " FOR UPDATE" : ""),
                schemeId);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + schemeId);
        }
        String status = (String) rows.get(0).get("status");
        int version = ((Number) rows.get(0).get("current_version")).intValue();
        LocalDate end = ((java.sql.Date) rows.get(0).get("end_date")).toLocalDate();

        Integer rules = jdbc.queryForObject(
                "SELECT COUNT(*) FROM scheme_criterion WHERE scheme_id = ? AND scheme_version = ?",
                Integer.class, schemeId, version);
        Integer weighted = jdbc.queryForObject(
                "SELECT COALESCE(SUM(max_points), 0) FROM scheme_criterion "
                        + "WHERE scheme_id = ? AND scheme_version = ? AND criterion_type = 'WEIGHTED'",
                Integer.class, schemeId, version);
        BigDecimal instalments = jdbc.queryForObject(
                "SELECT COALESCE(SUM(percentage), 0) FROM scheme_disburse_rule WHERE scheme_id = ? AND scheme_version = ?",
                BigDecimal.class, schemeId, version);
        BigDecimal budget = jdbc.queryForObject(
                "SELECT COALESCE(SUM(allocated), 0) FROM regional_budget WHERE scheme_id = ?",
                BigDecimal.class, schemeId);

        List<ReadinessResponse.Check> checks = new ArrayList<>();
        checks.add(new ReadinessResponse.Check("Eligibility rules defined", rules != null && rules > 0,
                rules + " rule(s) in version " + version));
        checks.add(new ReadinessResponse.Check("Weighted points add up to 100", weighted != null && weighted == 100,
                "Now " + weighted));
        checks.add(new ReadinessResponse.Check("Instalment plan adds up to 100%",
                instalments != null && instalments.compareTo(new BigDecimal("100")) == 0,
                "Now " + (instalments == null ? "0" : instalments.stripTrailingZeros().toPlainString()) + "%"));
        checks.add(new ReadinessResponse.Check("Budget allocated to at least one district",
                budget != null && budget.signum() > 0, "Allocated " + budget));
        checks.add(new ReadinessResponse.Check("End date has not passed", !end.isBefore(LocalDate.now()),
                "Ends " + end));

        boolean ready = checks.stream().allMatch(ReadinessResponse.Check::passed);
        return new ReadinessResponse(schemeId, status, version, ready, checks);
    }
}