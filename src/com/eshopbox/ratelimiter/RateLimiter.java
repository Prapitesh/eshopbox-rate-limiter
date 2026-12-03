package com.eshopbox.ratelimiter;

public class RateLimiter {
    private final int limit;
    private long lastSecond;
    private int count;

    public RateLimiter(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive");
        }
        this.limit = limit;
        lastSecond = System.currentTimeMillis() / 1000;
    }

    public synchronized boolean allowRequest() {
        long currentSecond = System.currentTimeMillis() / 1000;

        if (currentSecond < lastSecond) {
            return false;
        }

        if (currentSecond > lastSecond) {
            lastSecond = currentSecond;
            count = 0;
        }

        if (count >= limit) {
            return false;
        }

        count++;
        return true;
    }
}
