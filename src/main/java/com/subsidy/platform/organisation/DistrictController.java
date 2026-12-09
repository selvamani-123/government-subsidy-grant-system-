package com.subsidy.platform.organisation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** District list for dropdowns (budget allocation, registration). Any logged-in user. */
@RestController
public class DistrictController {

    public record DistrictResponse(Long id, String name, String region) {
    }

    private final JdbcTemplate jdbc;

    public DistrictController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/districts")
    public List<DistrictResponse> list() {
        return jdbc.query(
                "SELECT d.id, d.name, r.name AS region FROM district d "
                        + "JOIN region r ON r.id = d.region_id ORDER BY d.name",
                (rs, i) -> new DistrictResponse(rs.getLong("id"), rs.getString("name"), rs.getString("region")));
    }
}