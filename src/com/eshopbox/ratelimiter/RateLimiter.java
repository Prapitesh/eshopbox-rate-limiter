package com.eshopbox.ratelimiter;

import java.time.Instant;
import java.util.Objects;
import java.util.function.LongSupplier;

/** A shared, thread-safe fixed-window rate limiter. */
public final class RateLimiter {
    private final int limit;
    private final LongSupplier currentSecond;
    private long windowSecond = Long.MIN_VALUE;
    private int accepted;

    public RateLimiter(int limit) {
        this(limit, () -> Instant.now().getEpochSecond());
    }

    // Injectable clock makes tests deterministic.
    RateLimiter(int limit, LongSupplier currentSecond) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive");
        }
        this.limit = limit;
        this.currentSecond = Objects.requireNonNull(currentSecond);
    }

    public synchronized boolean allowRequest() {
        long now = currentSecond.getAsLong();

        // Reject if the wall clock moves backwards.
        if (now < windowSecond) {
            return false;
        }

        if (now > windowSecond) {
            windowSecond = now;
            accepted = 0;
        }

        if (accepted >= limit) {
            return false;
        }

        accepted++;
        return true;
    }
}
