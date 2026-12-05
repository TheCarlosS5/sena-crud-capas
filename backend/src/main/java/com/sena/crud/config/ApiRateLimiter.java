package com.sena.crud.config;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

final class ApiRateLimiter {

    private final long windowNanos;
    private final LongSupplier clock;
    private final Quota reads;
    private final Quota writes;
    private long windowStart;

    ApiRateLimiter(ApiLimitSettings settings, LongSupplier clock) {
        this.clock = clock;
        windowNanos = Duration.ofSeconds(settings.windowSeconds()).toNanos();
        reads = new Quota(settings.readsPerClient(), settings.readsGlobal());
        writes = new Quota(settings.writesPerClient(), settings.writesGlobal());
        windowStart = clock.getAsLong();
    }

    synchronized long retryAfter(String client, boolean write) {
        long now = clock.getAsLong();
        long elapsed = now - windowStart;
        if (elapsed >= windowNanos) {
            windowStart = now;
            elapsed = 0;
            reads.reset();
            writes.reset();
        }
        Quota quota = write ? writes : reads;
        return quota.admit(client) ? 0 : 1 + TimeUnit.NANOSECONDS.toSeconds(windowNanos - elapsed - 1);
    }

    private static final class Quota {
        private final int perClient;
        private final int global;
        private final Map<String, Integer> accepted = new HashMap<>();
        private int total;

        private Quota(int perClient, int global) {
            this.perClient = perClient;
            this.global = global;
        }

        private boolean admit(String client) {
            int count = accepted.getOrDefault(client, 0);
            if (total >= global || count >= perClient) {
                return false;
            }
            accepted.put(client, count + 1);
            total++;
            return true;
        }

        private void reset() {
            accepted.clear();
            total = 0;
        }
    }
}
