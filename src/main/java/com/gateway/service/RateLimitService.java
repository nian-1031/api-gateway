package com.gateway.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class RateLimitService {

    private static final int DEFAULT_RPM = 60; // requests per minute

    private final Map<Long, ConcurrentLinkedDeque<Long>> tokenWindows = new ConcurrentHashMap<>();

    /**
     * Returns true if the request is allowed (within rate limit).
     * Uses a sliding-window counter per token.
     */
    public boolean allow(Long tokenId) {
        return allow(tokenId, DEFAULT_RPM);
    }

    public boolean allow(Long tokenId, int rpm) {
        long now = System.currentTimeMillis();
        long windowStart = now - 60_000; // 1 minute ago

        ConcurrentLinkedDeque<Long> deque = tokenWindows
            .computeIfAbsent(tokenId, k -> new ConcurrentLinkedDeque<>());

        // Remove timestamps outside the window
        while (!deque.isEmpty() && deque.peekFirst() != null && deque.peekFirst() < windowStart) {
            deque.pollFirst();
        }

        if (deque.size() >= rpm) {
            return false;
        }

        deque.addLast(now);
        return true;
    }

    /**
     * Clean up stale entries periodically (called by scheduler).
     */
    public int cleanup() {
        long now = System.currentTimeMillis();
        long cutoff = now - 120_000; // 2 min unused
        int removed = 0;
        for (var it = tokenWindows.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            ConcurrentLinkedDeque<Long> deque = entry.getValue();
            while (!deque.isEmpty() && deque.peekFirst() != null && deque.peekFirst() < cutoff) {
                deque.pollFirst();
            }
            if (deque.isEmpty()) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }
}
