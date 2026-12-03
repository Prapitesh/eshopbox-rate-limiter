package com.eshopbox.ratelimiter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** Standalone tests: run this class with Java, no JUnit required. */
public final class RateLimiterTest {
    public static void main(String[] args) throws Exception {
        testSequential();
        testInvalidLimits();
        testClockRollback();
        testIndependentInstances();
        testConcurrentWindows();
        System.out.println("ALL TESTS PASSED");
    }

    private static void testSequential() {
        AtomicLong second = new AtomicLong(100);
        RateLimiter limiter = new RateLimiter(3, second::get);
        for (int i = 0; i < 3; i++) {
            check(limiter.allowRequest(), "Within limit");
        }
        check(!limiter.allowRequest(), "Fourth request must fail");
        check(!limiter.allowRequest(), "Rejected calls must remain rejected");
        second.incrementAndGet();
        check(limiter.allowRequest(), "Next second must reset");
        second.addAndGet(10);
        check(limiter.allowRequest(), "Skipped seconds must reset");
        System.out.println("PASS: sequential limit and window reset");
    }

    private static void testInvalidLimits() {
        for (int limit : new int[]{0, -1}) {
            try {
                new RateLimiter(limit);
                throw new AssertionError("Invalid limit accepted: " + limit);
            } catch (IllegalArgumentException expected) {
                // Expected.
            }
        }
        System.out.println("PASS: invalid limits rejected");
    }

    private static void testClockRollback() {
        AtomicLong second = new AtomicLong(100);
        RateLimiter limiter = new RateLimiter(1, second::get);
        check(limiter.allowRequest(), "Initial request");
        second.set(99);
        check(!limiter.allowRequest(), "Backward clock must not reset");
        second.set(100);
        check(!limiter.allowRequest(), "Old allowance must not be restored");
        second.set(101);
        check(limiter.allowRequest(), "Forward clock must reset");
        System.out.println("PASS: backward clock and recovery");
    }

    private static void testIndependentInstances() {
        AtomicLong second = new AtomicLong(100);
        RateLimiter a = new RateLimiter(1, second::get);
        RateLimiter b = new RateLimiter(1, second::get);
        check(a.allowRequest() && b.allowRequest(), "Independent quotas");
        check(!a.allowRequest() && !b.allowRequest(), "Independent limits");
        System.out.println("PASS: independent channel limiters");
    }

    private static void testConcurrentWindows() throws Exception {
        AtomicLong second = new AtomicLong(100);
        ExecutorService pool = Executors.newFixedThreadPool(16);
        try {
            for (int limit : new int[]{1, 10, 100}) {
                RateLimiter limiter = new RateLimiter(limit, second::get);
                for (int window = 0; window < 10; window++) {
                    second.incrementAndGet();
                    int accepted = concurrentRequests(pool, limiter, 1000);
                    check(accepted == limit,
                            "Window " + window + ": expected " + limit
                                    + ", got " + accepted);
                    check(!limiter.allowRequest(), "Full window must reject");
                }
                System.out.printf(
                        "PASS: limit=%d, 1000 requests/window, 10 windows%n",
                        limit);
            }
        } finally {
            pool.shutdownNow();
            check(pool.awaitTermination(5, TimeUnit.SECONDS),
                    "Executor did not terminate");
        }
    }

    private static int concurrentRequests(ExecutorService pool,
                                          RateLimiter limiter,
                                          int requests) throws Exception {
        CountDownLatch ready = new CountDownLatch(16);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        try {
            for (int i = 0; i < requests; i++) {
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return limiter.allowRequest();
                }));
            }
            check(ready.await(5, TimeUnit.SECONDS), "Workers not ready");
        } finally {
            start.countDown();
        }

        int accepted = 0;
        for (Future<Boolean> result : results) {
            if (result.get(5, TimeUnit.SECONDS)) {
                accepted++;
            }
        }
        return accepted;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
