package com.subsidy.platform.integration;

import com.subsidy.platform.integration.IntegrationDtos.DisbursementLine;
import com.subsidy.platform.integration.IntegrationDtos.LookupResponse;
import com.subsidy.platform.integration.IntegrationDtos.TreasuryStatusRequest;
import com.subsidy.platform.integration.IntegrationDtos.TreasuryStatusResponse;
import com.subsidy.platform.intake.entity.ApplicationStatus;
import com.subsidy.platform.intake.service.WorkflowService;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Service
public class IntegrationService {

    private final JdbcTemplate jdbc;
    private final WorkflowService workflowService;

    public IntegrationService(JdbcTemplate jdbc, WorkflowService workflowService) {
        this.jdbc = jdbc;
        this.workflowService = workflowService;
    }

    /** Treasury confirms a payment or reports that it failed. A failure is reversed automatically. */
    @Transactional
    public TreasuryStatusResponse treasuryStatus(TreasuryStatusRequest req) {
        String ref = req.paymentReference().trim();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT i.id, i.status, i.amount, i.installment_no, a.id AS app_id, a.scheme_id, a.district_id, "
                        + "a.status AS app_status FROM disbursement_installment i "
                        + "JOIN application a ON a.id = i.application_id "
                        + "WHERE i.payment_reference = ? FOR UPDATE OF i", ref);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown payment reference: " + ref);
        }
        Map<String, Object> r = rows.get(0);
        long instId = ((Number) r.get("id")).longValue();
        long appId = ((Number) r.get("app_id")).longValue();
        String instStatus = (String) r.get("status");
        BigDecimal amount = (BigDecimal) r.get("amount");
        int no = ((Number) r.get("installment_no")).intValue();
        ApplicationStatus appStatus = ApplicationStatus.valueOf((String) r.get("app_status"));

        if (!"PAID".equals(instStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Instalment is not in PAID state (status: " + instStatus + ")");
        }

        if ("SUCCESS".equals(req.status())) {
            workflowService.record(appId, appStatus, appStatus, null,
                    "Treasury confirmed payment of instalment " + no + " (ref " + ref + ")");
            return new TreasuryStatusResponse(ref, "CONFIRMED", "PAID", "Payment confirmed by treasury");
        }

        // FAILED: money did not reach the beneficiary, so undo the payment
        int budgetRows = jdbc.update(
                "UPDATE regional_budget SET disbursed = disbursed - ?, committed = committed + ?, updated_at = now() "
                        + "WHERE scheme_id = ? AND district_id = ? AND disbursed >= ?",
                amount, amount, r.get("scheme_id"), r.get("district_id"), amount);
        if (budgetRows != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Budget could not be reversed for this payment");
        }
        jdbc.update("UPDATE disbursement_installment SET status = 'READY', paid_at = NULL, payment_reference = NULL, "
                + "updated_at = now() WHERE id = ?", instId);

        String reason = req.reason() == null || req.reason().isBlank() ? "no reason given" : req.reason().trim();
        workflowService.record(appId, appStatus, appStatus, null,
                "Treasury reported payment FAILED for instalment " + no + " (ref " + ref + "): " + reason
                        + ". Payment reversed; instalment is READY to be released again");
        return new TreasuryStatusResponse(ref, "REVERSED", "READY",
                "Payment reversed. Amount returned to committed budget.");
    }

    /** Paid instalments in a date range, for treasury reconciliation. */
    @Transactional(readOnly = true)
    public List<DisbursementLine> disbursements(Long schemeId, LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now().minusDays(30) : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        return jdbc.query(
                "SELECT i.payment_reference, a.application_number, i.installment_no, i.amount, i.paid_at, d.name AS district "
                        + "FROM disbursement_installment i JOIN application a ON a.id = i.application_id "
                        + "JOIN district d ON d.id = a.district_id "
                        + "WHERE a.scheme_id = ? AND i.status = 'PAID' AND i.paid_at >= ? AND i.paid_at < ? "
                        + "ORDER BY i.paid_at",
                (rs, i) -> new DisbursementLine(rs.getString("payment_reference"), rs.getString("application_number"),
                        rs.getInt("installment_no"), rs.getBigDecimal("amount"),
                        rs.getTimestamp("paid_at").toInstant(), rs.getString("district")),
                schemeId, Timestamp.valueOf(start.atStartOfDay()), Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
    }

    /** Is this National ID already a beneficiary? No name, no address is returned. */
    @Transactional(readOnly = true)
    public LookupResponse lookup(String nationalId) {
        String hash = sha256(nationalId);
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT b.id, b.national_id_last4, d.name AS district FROM beneficiary b "
                        + "JOIN district d ON d.id = b.district_id WHERE b.national_id_hash = ?", hash);
        if (rows.isEmpty()) {
            return new LookupResponse(false, null, null, 0, 0);
        }
        Map<String, Object> b = rows.get(0);
        long id = ((Number) b.get("id")).longValue();
        Integer open = jdbc.queryForObject(
                "SELECT COUNT(*) FROM application WHERE beneficiary_id = ? AND status NOT IN ('REJECTED', 'APPROVED')",
                Integer.class, id);
        Integer sanctioned = jdbc.queryForObject(
                "SELECT COUNT(*) FROM application WHERE beneficiary_id = ? AND status = 'APPROVED'",
                Integer.class, id);
        return new LookupResponse(true, "XXXXXXXX" + b.get("national_id_last4"), (String) b.get("district"),
                open == null ? 0 : open, sanctioned == null ? 0 : sanctioned);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}