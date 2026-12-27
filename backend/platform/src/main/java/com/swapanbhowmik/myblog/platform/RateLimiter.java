package com.swapanbhowmik.myblog.platform;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * Allows a number of events per key in a sliding window. It counts in memory, so each running copy of
 * a service has its own count.
 */
public final class RateLimiter {
    private final int limit;
    private final Duration window;
    private final Clock clock;
    private final Map<String, ArrayDeque<Instant>> events = new HashMap<>();

    public RateLimiter(int limit, Duration window, Clock clock) {
        this.limit = limit;
        this.window = window;
        this.clock = clock;
    }

    /** Records an event, unless the key has already used its allowance. */
    public synchronized boolean tryAcquire(String key) {
        if (isExhausted(key)) {
            return false;
        }
        events.computeIfAbsent(key, k -> new ArrayDeque<>()).addLast(clock.instant());
        return true;
    }

    public synchronized boolean isExhausted(String key) {
        dropExpired();
        var recent = events.get(key);
        return recent != null && recent.size() >= limit;
    }

    public synchronized void reset(String key) {
        events.remove(key);
    }

    private void dropExpired() {
        var cutoff = clock.instant().minus(window);
        events.values().removeIf(times -> {
            while (!times.isEmpty() && !times.peekFirst().isAfter(cutoff)) {
                times.removeFirst();
            }
            return times.isEmpty();
        });
    }
}
