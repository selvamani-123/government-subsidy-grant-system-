package com.subsidy.platform;

import com.subsidy.platform.security.LoginRateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class LoginRateLimitingTest {

    private LoginRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        // max 5 failed attempts, 15 min window, 15 min block, 20 max IP attempts
        rateLimiter = new LoginRateLimiter(5, 15, 15, 20);
    }

    @Test
    @DisplayName("P0.2 Rate Limiter: 4 failed attempts do not lock account")
    void testUnderThresholdDoesNotLock() {
        String username = "citizen_user";
        String ip = "192.168.1.50";

        for (int i = 0; i < 4; i++) {
            rateLimiter.checkLoginAllowed(username, ip);
            rateLimiter.recordFailure(username, ip);
        }

        assertThat(rateLimiter.isAccountLocked(username)).isFalse();
        // 5th attempt allowed to try
        rateLimiter.checkLoginAllowed(username, ip);
    }

    @Test
    @DisplayName("P0.2 Rate Limiter: 5 consecutive failed attempts lock the user account (429)")
    void testFifthFailedAttemptLocksAccount() {
        String username = "target_account";
        String ip = "192.168.1.100";

        for (int i = 0; i < 5; i++) {
            rateLimiter.recordFailure(username, ip);
        }

        assertThat(rateLimiter.isAccountLocked(username)).isTrue();
        assertThatThrownBy(() -> rateLimiter.checkLoginAllowed(username, ip))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("429 TOO_MANY_REQUESTS")
                .hasMessageContaining("Account is temporarily locked");
    }

    @Test
    @DisplayName("P0.2 Rate Limiter: Successful login clears previous failed attempts")
    void testSuccessfulLoginClearsFailedAttempts() {
        String username = "recovery_user";
        String ip = "10.0.0.5";

        for (int i = 0; i < 4; i++) {
            rateLimiter.recordFailure(username, ip);
        }

        // Login succeeds
        rateLimiter.recordSuccess(username, ip);
        assertThat(rateLimiter.isAccountLocked(username)).isFalse();

        // Should allow 4 more failures without locking
        for (int i = 0; i < 4; i++) {
            rateLimiter.checkLoginAllowed(username, ip);
            rateLimiter.recordFailure(username, ip);
        }
        assertThat(rateLimiter.isAccountLocked(username)).isFalse();
    }

    @Test
    @DisplayName("P0.2 Rate Limiter: Username normalization ensures case-insensitive throttling")
    void testUsernameNormalization() {
        String ip = "10.0.0.20";

        rateLimiter.recordFailure("TestUser@Gov.In", ip);
        rateLimiter.recordFailure("testuser@gov.in", ip);
        rateLimiter.recordFailure("TESTUSER@GOV.IN", ip);
        rateLimiter.recordFailure(" testuser@gov.in ", ip);
        rateLimiter.recordFailure("TestUser@gov.in", ip);

        assertThat(rateLimiter.isAccountLocked("testuser@gov.in")).isTrue();
        assertThatThrownBy(() -> rateLimiter.checkLoginAllowed("TestUser@Gov.In", ip))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("429 TOO_MANY_REQUESTS");
    }

    @Test
    @DisplayName("P0.2 Rate Limiter: IP brute force protection across multiple accounts (429)")
    void testIpRateLimitingAcrossAccounts() {
        String attackerIp = "203.0.113.42";

        for (int i = 1; i <= 20; i++) {
            rateLimiter.recordFailure("victim_user_" + i, attackerIp);
        }

        // IP is now locked even for a new user
        assertThatThrownBy(() -> rateLimiter.checkLoginAllowed("brand_new_user", attackerIp))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("429 TOO_MANY_REQUESTS")
                .hasMessageContaining("IP address");
    }
}
