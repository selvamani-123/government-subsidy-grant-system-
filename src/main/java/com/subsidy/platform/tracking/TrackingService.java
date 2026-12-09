package com.subsidy.platform.tracking;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Service
public class TrackingService {

    private record Row(Long id, String number, String status, BigDecimal amount, Instant submittedAt,
                       String fullName, String schemeName, String districtName) {
    }

    private record Payments(int total, int paid, BigDecimal paidAmount) {
    }

    private final JdbcTemplate jdbc;

    public TrackingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public TrackResponse track(TrackRequest request) {
        List<Row> rows = jdbc.query(
                "SELECT a.id, a.application_number, a.status, a.amount_requested, a.submitted_at, "
                        + "b.full_name, s.name AS scheme_name, d.name AS district_name "
                        + "FROM application a "
                        + "JOIN beneficiary b ON b.id = a.beneficiary_id "
                        + "JOIN scheme s ON s.id = a.scheme_id "
                        + "JOIN district d ON d.id = a.district_id "
                        + "WHERE a.application_number = ? AND b.phone = ?",
                (rs, i) -> {
                    Timestamp submitted = rs.getTimestamp("submitted_at");
                    return new Row(rs.getLong("id"), rs.getString("application_number"), rs.getString("status"),
                            rs.getBigDecimal("amount_requested"), submitted == null ? null : submitted.toInstant(),
                            rs.getString("full_name"), rs.getString("scheme_name"), rs.getString("district_name"));
                },
                request.applicationNumber().trim().toUpperCase(), request.mobile().trim());

        // Same message whether the number or the mobile is wrong, so nobody can guess valid numbers
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No application found for this application number and mobile number. Please check both and try again.");
        }
        Row r = rows.get(0);

        Payments p = jdbc.queryForObject(
                "SELECT COUNT(*) AS total, COUNT(*) FILTER (WHERE status = 'PAID') AS paid, "
                        + "COALESCE(SUM(amount) FILTER (WHERE status = 'PAID'), 0) AS paid_amount "
                        + "FROM disbursement_installment WHERE application_id = ?",
                (rs, i) -> new Payments(rs.getInt("total"), rs.getInt("paid"), rs.getBigDecimal("paid_amount")),
                r.id());

        Timestamp last = jdbc.queryForObject(
                "SELECT MAX(changed_at) FROM workflow_history WHERE application_id = ?", Timestamp.class, r.id());

        return new TrackResponse(r.number(), maskName(r.fullName()), r.schemeName(), r.districtName(), r.status(),
                r.submittedAt(), last == null ? r.submittedAt() : last.toInstant(),
                r.amount(), p.paidAmount(), p.paid(), p.total(), nextStep(r.status(), p));
    }

    /** "Sunita Jadhav" becomes "Sunita J." */
    private static String maskName(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        return parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }

    private static String nextStep(String status, Payments p) {
        return switch (status) {
            case "SUBMITTED" -> "Your application has been received. The district office will check your eligibility.";
            case "ELIGIBILITY_SCORED", "FIELD_VERIFICATION" ->
                    "A field officer will visit your site to verify the details. Please keep your land documents ready.";
            case "DISTRICT_REVIEW" -> "The District Officer is reviewing the field verification report.";
            case "FINANCE_REVIEW" -> "Approved by the district. Waiting for financial sanction.";
            case "APPROVED" -> (p.total() > 0 && p.paid() == p.total())
                    ? "All instalments have been paid. Please keep your utilisation certificate safe."
                    : "Sanctioned. The next instalment is released after your proof of work is verified by the district office.";
            case "ON_HOLD" -> "Approved, but the district budget is temporarily exhausted. It will move ahead when funds are allocated.";
            case "RETURNED_FOR_CORRECTION" -> "Some details need correction. Please contact your District Agriculture Office.";
            case "REJECTED" -> "Your application was not approved. Contact your District Agriculture Office for the reason. You may apply again.";
            default -> "Please contact your District Agriculture Office.";
        };
    }
}