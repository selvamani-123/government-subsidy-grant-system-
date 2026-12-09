package com.subsidy.platform.analytics.service;

import com.subsidy.platform.analytics.dto.SchemeAnalyticsResponse;
import com.subsidy.platform.analytics.dto.SchemeAnalyticsResponse.AmountRow;
import com.subsidy.platform.analytics.dto.SchemeAnalyticsResponse.CountRow;
import com.subsidy.platform.analytics.dto.SchemeAnalyticsResponse.DistrictSummary;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal LOW_BUDGET_PERCENT = new BigDecimal("10");

    // Days between submission and finance approval
    private static final String APPROVAL_DAYS =
            "AVG(EXTRACT(EPOCH FROM (aa.decided_at - a.submitted_at)) / 86400.0)";

    private final JdbcTemplate jdbc;

    public AnalyticsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public SchemeAnalyticsResponse schemeSummary(Long schemeId) {
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM scheme WHERE id = ?", Integer.class, schemeId);
        if (exists == null || exists == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + schemeId);
        }

        // 1. Approval speed per district
        Map<Long, BigDecimal> daysByDistrict = new HashMap<>();
        jdbc.query("SELECT a.district_id, " + APPROVAL_DAYS + " AS days "
                        + "FROM approval_action aa JOIN application a ON a.id = aa.application_id "
                        + "WHERE a.scheme_id = ? AND aa.stage = 'FINANCE' AND aa.decision = 'APPROVE' "
                        + "GROUP BY a.district_id",
                rs -> { daysByDistrict.put(rs.getLong("district_id"), round(rs.getBigDecimal("days"))); },
                schemeId);

        // 2. Budget per district
        List<DistrictSummary> districts = jdbc.query(
                "SELECT district_id, allocated, reserved, committed, disbursed FROM regional_budget "
                        + "WHERE scheme_id = ? ORDER BY district_id",
                (rs, i) -> {
                    BigDecimal allocated = rs.getBigDecimal("allocated");
                    BigDecimal reserved = rs.getBigDecimal("reserved");
                    BigDecimal committed = rs.getBigDecimal("committed");
                    BigDecimal disbursed = rs.getBigDecimal("disbursed");
                    long districtId = rs.getLong("district_id");
                    return new DistrictSummary(districtId, allocated, reserved, committed, disbursed,
                            allocated.subtract(reserved).subtract(committed).subtract(disbursed),
                            percent(disbursed, allocated), daysByDistrict.get(districtId));
                }, schemeId);

        BigDecimal totalAllocated = districts.stream().map(DistrictSummary::allocated)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalDisbursed = districts.stream().map(DistrictSummary::disbursed)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 3. Overall approval speed
        BigDecimal avgDays = round(jdbc.queryForObject(
                "SELECT " + APPROVAL_DAYS + " FROM approval_action aa "
                        + "JOIN application a ON a.id = aa.application_id "
                        + "WHERE a.scheme_id = ? AND aa.stage = 'FINANCE' AND aa.decision = 'APPROVE'",
                BigDecimal.class, schemeId));

        // 4. Where applications are in the pipeline
        List<CountRow> byStatus = jdbc.query(
                "SELECT status, COUNT(*) AS n FROM application WHERE scheme_id = ? GROUP BY status ORDER BY status",
                (rs, i) -> new CountRow(rs.getString("status"), rs.getLong("n")), schemeId);

        // 5. Who is applying
        List<AmountRow> byCategory = jdbc.query(
                "SELECT b.category, COUNT(*) AS n, COALESCE(SUM(a.amount_requested), 0) AS amt "
                        + "FROM application a JOIN beneficiary b ON b.id = a.beneficiary_id "
                        + "WHERE a.scheme_id = ? GROUP BY b.category ORDER BY b.category",
                (rs, i) -> new AmountRow(rs.getString("category"), rs.getLong("n"), rs.getBigDecimal("amt")),
                schemeId);

        // 6. Payment and compliance health
        List<AmountRow> installments = jdbc.query(
                "SELECT i.status, COUNT(*) AS n, COALESCE(SUM(i.amount), 0) AS amt "
                        + "FROM disbursement_installment i JOIN application a ON a.id = i.application_id "
                        + "WHERE a.scheme_id = ? GROUP BY i.status ORDER BY i.status",
                (rs, i) -> new AmountRow(rs.getString("status"), rs.getLong("n"), rs.getBigDecimal("amt")),
                schemeId);

        long pendingProofs = count(
                "SELECT COUNT(*) FROM compliance_submission s JOIN application a ON a.id = s.application_id "
                        + "WHERE a.scheme_id = ? AND s.status = 'SUBMITTED'", schemeId);

        long overdueVisits = count(
                "SELECT COUNT(*) FROM verification_task t JOIN application a ON a.id = t.application_id "
                        + "WHERE a.scheme_id = ? AND t.status = 'PENDING' AND t.due_date < CURRENT_DATE", schemeId);

        // 7. Plain-English alerts an administrator can act on
        List<String> alerts = new ArrayList<>();
        for (DistrictSummary d : districts) {
            if (d.allocated().signum() > 0
                    && percent(d.available(), d.allocated()).compareTo(LOW_BUDGET_PERCENT) < 0) {
                alerts.add("District " + d.districtId() + ": less than 10% of budget left ("
                        + d.available() + " available)");
            }
        }
        long onHold = byStatus.stream().filter(r -> r.key().equals("ON_HOLD")).mapToLong(CountRow::count).sum();
        if (onHold > 0) {
            alerts.add(onHold + " application(s) ON HOLD waiting for budget");
        }
        long suspended = installments.stream().filter(r -> r.key().equals("SUSPENDED"))
                .mapToLong(AmountRow::count).sum();
        if (suspended > 0) {
            alerts.add(suspended + " installment(s) SUSPENDED for missed deadlines - officer decision needed");
        }
        if (pendingProofs > 0) {
            alerts.add(pendingProofs + " proof submission(s) waiting for officer review");
        }
        if (overdueVisits > 0) {
            alerts.add(overdueVisits + " field visit(s) past their due date");
        }

        return new SchemeAnalyticsResponse(schemeId, totalAllocated, totalDisbursed,
                percent(totalDisbursed, totalAllocated), avgDays, districts, byStatus, byCategory,
                installments, pendingProofs, overdueVisits, alerts);
    }

    private long count(String sql, Long schemeId) {
        Long n = jdbc.queryForObject(sql, Long.class, schemeId);
        return n == null ? 0 : n;
    }

    private static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return part.multiply(HUNDRED).divide(whole, 1, RoundingMode.HALF_UP);
    }

    private static BigDecimal round(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }
}