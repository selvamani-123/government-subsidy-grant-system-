package com.subsidy.platform.budget.service;

import com.subsidy.platform.budget.dto.AllocateBudgetRequest;
import com.subsidy.platform.budget.dto.BudgetResponse;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class BudgetService {

    private static final String SELECT_ROW =
            "SELECT scheme_id, district_id, allocated, reserved, committed, disbursed "
                    + "FROM regional_budget WHERE scheme_id = ? AND district_id = ?";

    private static final RowMapper<BudgetResponse> MAPPER = (rs, i) -> BudgetResponse.of(
            rs.getLong("scheme_id"), rs.getLong("district_id"),
            rs.getBigDecimal("allocated"), rs.getBigDecimal("reserved"),
            rs.getBigDecimal("committed"), rs.getBigDecimal("disbursed"));

    private final JdbcTemplate jdbc;

    public BudgetService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public BudgetResponse allocate(Long schemeId, AllocateBudgetRequest request) {
        // Lock the scheme row so two allocations cannot pass the total at the same time
        List<BigDecimal> totals = jdbc.query(
                "SELECT total_budget FROM scheme WHERE id = ? FOR UPDATE",
                (rs, i) -> rs.getBigDecimal(1), schemeId);
        if (totals.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + schemeId);
        }

        Integer districts = jdbc.queryForObject(
                "SELECT COUNT(*) FROM district WHERE id = ?", Integer.class, request.districtId());
        if (districts == null || districts == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "District not found: " + request.districtId());
        }

        BigDecimal others = jdbc.queryForObject(
                "SELECT COALESCE(SUM(allocated), 0) FROM regional_budget "
                        + "WHERE scheme_id = ? AND district_id <> ?",
                BigDecimal.class, schemeId, request.districtId());
        if (others.add(request.allocated()).compareTo(totals.get(0)) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Total allocation would be more than the scheme budget of " + totals.get(0));
        }

        List<BudgetResponse> existing = jdbc.query(
                SELECT_ROW + " FOR UPDATE", MAPPER, schemeId, request.districtId());
        if (existing.isEmpty()) {
            jdbc.update("INSERT INTO regional_budget (scheme_id, district_id, allocated) VALUES (?, ?, ?)",
                    schemeId, request.districtId(), request.allocated());
        } else {
            BudgetResponse e = existing.get(0);
            BigDecimal used = e.reserved().add(e.committed()).add(e.disbursed());
            if (request.allocated().compareTo(used) < 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Allocation cannot be lower than the amount already used: " + used);
            }
            jdbc.update("UPDATE regional_budget SET allocated = ?, updated_at = now() "
                            + "WHERE scheme_id = ? AND district_id = ?",
                    request.allocated(), schemeId, request.districtId());
        }
        return jdbc.queryForObject(SELECT_ROW, MAPPER, schemeId, request.districtId());
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> list(Long schemeId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM scheme WHERE id = ?", Integer.class, schemeId);
        if (count == null || count == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Scheme not found: " + schemeId);
        }
        return jdbc.query(
                "SELECT scheme_id, district_id, allocated, reserved, committed, disbursed "
                        + "FROM regional_budget WHERE scheme_id = ? ORDER BY district_id",
                MAPPER, schemeId);
    }

    /** Allocated -> Reserved. Locks the district row. Returns false if there is not enough money. */
    @Transactional
    public boolean reserve(Long schemeId, Long districtId, BigDecimal amount) {
        List<BudgetResponse> rows = jdbc.query(SELECT_ROW + " FOR UPDATE", MAPPER, schemeId, districtId);
        if (rows.isEmpty() || rows.get(0).available().compareTo(amount) < 0) {
            return false;
        }
        jdbc.update("UPDATE regional_budget SET reserved = reserved + ?, updated_at = now() "
                + "WHERE scheme_id = ? AND district_id = ?", amount, schemeId, districtId);
        return true;
    }

    /** Reserved -> back to available (used when an application is rejected). */
    @Transactional
    public void release(Long schemeId, Long districtId, BigDecimal amount) {
        List<BudgetResponse> rows = jdbc.query(SELECT_ROW + " FOR UPDATE", MAPPER, schemeId, districtId);
        if (rows.isEmpty() || rows.get(0).reserved().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No reserved amount to release");
        }
        jdbc.update("UPDATE regional_budget SET reserved = reserved - ?, updated_at = now() "
                + "WHERE scheme_id = ? AND district_id = ?", amount, schemeId, districtId);
    }

    /** Reserved -> Committed (Finance sign-off). Locks the district row. */
    @Transactional
    public void commit(Long schemeId, Long districtId, BigDecimal amount) {
        List<BudgetResponse> rows = jdbc.query(SELECT_ROW + " FOR UPDATE", MAPPER, schemeId, districtId);
        if (rows.isEmpty() || rows.get(0).reserved().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This amount is not reserved for the district, so it cannot be committed");
        }
        jdbc.update("UPDATE regional_budget SET reserved = reserved - ?, committed = committed + ?, "
                        + "updated_at = now() WHERE scheme_id = ? AND district_id = ?",
                amount, amount, schemeId, districtId);
    }

    /** Committed -> Disbursed (an installment is paid). Locks the district row. */
    @Transactional
    public void disburse(Long schemeId, Long districtId, BigDecimal amount) {
        List<BudgetResponse> rows = jdbc.query(SELECT_ROW + " FOR UPDATE", MAPPER, schemeId, districtId);
        if (rows.isEmpty() || rows.get(0).committed().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This amount is not committed for the district, so it cannot be paid");
        }
        jdbc.update("UPDATE regional_budget SET committed = committed - ?, disbursed = disbursed + ?, "
                        + "updated_at = now() WHERE scheme_id = ? AND district_id = ?",
                amount, amount, schemeId, districtId);
    }

    /** Rolls back committed budget on transaction rejection (e.g. NACK settlement return). */
    @Transactional
    public void rollbackCommittedBudget(Long schemeId, Long districtId, BigDecimal amount) {
        List<BudgetResponse> rows = jdbc.query(SELECT_ROW + " FOR UPDATE", MAPPER, schemeId, districtId);
        if (!rows.isEmpty()) {
            jdbc.update("UPDATE regional_budget SET committed = GREATEST(0, committed - ?), reserved = reserved + ?, "
                            + "updated_at = now() WHERE scheme_id = ? AND district_id = ?",
                    amount, amount, schemeId, districtId);
        }
    }
}