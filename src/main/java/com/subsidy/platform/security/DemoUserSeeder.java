package com.subsidy.platform.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates demo users for local testing only. Never runs in production. */
@Component
@Profile("local")
public class DemoUserSeeder implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoUserSeeder(JdbcTemplate jdbc, PasswordEncoder passwordEncoder,
                          @Value("${app.demo.password:Demo@1234}") String demoPassword) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seed("admin", "State Administrator", "admin@demo.gov.in", null, "ADMINISTRATOR");
        seed("field1", "Field Officer One", "field1@demo.gov.in", 1L, "FIELD_OFFICER");
        seed("district1", "District Officer One", "district1@demo.gov.in", 1L, "DISTRICT_OFFICER");
        seed("finance1", "Finance Approver One", "finance1@demo.gov.in", 1L, "FINANCE_APPROVER");
        seed("district2", "District Officer Two", "district2@demo.gov.in", 2L, "DISTRICT_OFFICER");
    }

    private void seed(String username, String fullName, String email, Long districtId, String role) {
        Integer exists = jdbc.queryForObject(
                "SELECT COUNT(*) FROM app_user WHERE username = ?", Integer.class, username);
        if (exists != null && exists > 0) {
            return;
        }
        Long userId = jdbc.queryForObject(
                "INSERT INTO app_user (username, password_hash, full_name, email, district_id) "
                        + "VALUES (?, ?, ?, ?, ?) RETURNING id",
                Long.class, username, passwordEncoder.encode(demoPassword), fullName, email, districtId);
        jdbc.update("INSERT INTO user_role (user_id, role_id) SELECT ?, id FROM app_role WHERE code = ?",
                userId, role);
    }
}