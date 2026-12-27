package com.velora.booking.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Small in-memory rate limiter for low-traffic deployments.
 * This protects public endpoints (login/booking) from obvious abuse.
 * For multi-instance production, use a shared store (e.g. Redis/Bucket4j).
 */
@Component
public class RateLimiter {

    private final Map<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public void check(String key, int maxRequests, long windowSeconds) {
        long now = Instant.now().getEpochSecond();
        long windowStart = now - windowSeconds;

        Deque<Long> bucket = buckets.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && bucket.peekFirst() < windowStart) {
                bucket.removeFirst();
            }
            if (bucket.size() >= maxRequests) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many requests. Please wait a moment and try again.");
            }
            bucket.addLast(now);
        }
    }

    public String key(String action, String identifier) {
        String safeIdentifier = identifier == null || identifier.isBlank() ? "unknown" : identifier.trim().toLowerCase();
        return action + ":" + safeIdentifier;
    }
}
