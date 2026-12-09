package com.subsidy.platform.tracking;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Public, no login. Rate-limited so nobody can try thousands of numbers. */
@RestController
public class TrackingController {

    private static final int MAX_ATTEMPTS = 10;
    private static final long WINDOW_MS = 60_000;

    private final TrackingService service;
    private final Map<String, Deque<Long>> attempts = new ConcurrentHashMap<>();

    public TrackingController(TrackingService service) {
        this.service = service;
    }

    @PostMapping("/api/public/track")
    public TrackResponse track(@Valid @RequestBody TrackRequest request, HttpServletRequest http) {
        checkRate(http.getRemoteAddr());
        return service.track(request);
    }

    private void checkRate(String ip) {
        long now = System.currentTimeMillis();
        Deque<Long> times = attempts.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() > WINDOW_MS) {
                times.pollFirst();
            }
            if (times.size() >= MAX_ATTEMPTS) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many attempts. Please wait one minute and try again.");
            }
            times.addLast(now);
        }
    }
}