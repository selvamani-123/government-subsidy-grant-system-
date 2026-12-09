package com.subsidy.platform.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe rate limiter and brute-force protection for user authentication.
 * Protects against credential stuffing and brute-force attacks across both
 * targeted user accounts and client IP addresses.
 */
@Component
public class LoginRateLimiter {

    private final int maxFailedAttempts;
    private final long windowMinutes;
    private final long blockDurationMinutes;
    private final int ipMaxAttempts;

    private static class AttemptTracker {
        int failedAttempts = 0;
        Instant firstAttemptAt = Instant.now();
        Instant lockedUntil = null;
    }

    private final Map<String, AttemptTracker> userAttempts = new ConcurrentHashMap<>();
    private final Map<String, AttemptTracker> ipAttempts = new ConcurrentHashMap<>();

    public LoginRateLimiter(
            @Value("${security.login.max-failed-attempts:5}") int maxFailedAttempts,
            @Value("${security.login.window-minutes:15}") long windowMinutes,
            @Value("${security.login.block-duration-minutes:15}") long blockDurationMinutes,
            @Value("${security.login.ip-max-attempts:20}") int ipMaxAttempts) {
        this.maxFailedAttempts = maxFailedAttempts;
        this.windowMinutes = windowMinutes;
        this.blockDurationMinutes = blockDurationMinutes;
        this.ipMaxAttempts = ipMaxAttempts;
    }

    public synchronized void checkLoginAllowed(String username, String clientIp) {
        Instant now = Instant.now();

        // 1. Check IP lock
        if (clientIp != null && !clientIp.isBlank()) {
            AttemptTracker ipTracker = ipAttempts.get(clientIp);
            if (ipTracker != null && ipTracker.lockedUntil != null) {
                if (now.isBefore(ipTracker.lockedUntil)) {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                            "Too many failed login requests from this IP address. Please try again later.");
                } else {
                    // Lock expired
                    ipAttempts.remove(clientIp);
                }
            }
        }

        // 2. Check Username/Account lock
        if (username != null && !username.isBlank()) {
            String normalizedUser = username.trim().toLowerCase();
            AttemptTracker userTracker = userAttempts.get(normalizedUser);
            if (userTracker != null && userTracker.lockedUntil != null) {
                if (now.isBefore(userTracker.lockedUntil)) {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                            "Account is temporarily locked due to multiple failed login attempts. Please try again later.");
                } else {
                    // Lock expired
                    userAttempts.remove(normalizedUser);
                }
            }
        }
    }

    public synchronized void recordFailure(String username, String clientIp) {
        Instant now = Instant.now();

        if (username != null && !username.isBlank()) {
            String normalizedUser = username.trim().toLowerCase();
            AttemptTracker tracker = userAttempts.computeIfAbsent(normalizedUser, k -> new AttemptTracker());
            if (now.isAfter(tracker.firstAttemptAt.plusSeconds(windowMinutes * 60))) {
                tracker.failedAttempts = 0;
                tracker.firstAttemptAt = now;
            }
            tracker.failedAttempts++;
            if (tracker.failedAttempts >= maxFailedAttempts) {
                tracker.lockedUntil = now.plusSeconds(blockDurationMinutes * 60);
            }
        }

        if (clientIp != null && !clientIp.isBlank()) {
            AttemptTracker ipTracker = ipAttempts.computeIfAbsent(clientIp, k -> new AttemptTracker());
            if (now.isAfter(ipTracker.firstAttemptAt.plusSeconds(windowMinutes * 60))) {
                ipTracker.failedAttempts = 0;
                ipTracker.firstAttemptAt = now;
            }
            ipTracker.failedAttempts++;
            if (ipTracker.failedAttempts >= ipMaxAttempts) {
                ipTracker.lockedUntil = now.plusSeconds(blockDurationMinutes * 60);
            }
        }
    }

    public synchronized void recordSuccess(String username, String clientIp) {
        if (username != null && !username.isBlank()) {
            userAttempts.remove(username.trim().toLowerCase());
        }
        if (clientIp != null && !clientIp.isBlank()) {
            ipAttempts.remove(clientIp);
        }
    }

    public synchronized void resetAll() {
        userAttempts.clear();
        ipAttempts.clear();
    }

    public synchronized boolean isAccountLocked(String username) {
        if (username == null) return false;
        AttemptTracker tracker = userAttempts.get(username.trim().toLowerCase());
        return tracker != null && tracker.lockedUntil != null && Instant.now().isBefore(tracker.lockedUntil);
    }
}
