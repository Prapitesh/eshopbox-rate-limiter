package com.eshopbox.ratelimiter;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class RateLimiterTest {
    public static void main(String[] args) throws InterruptedException {
        for (int limit : new int[]{1, 10, 100}) {
            RateLimiter limiter = new RateLimiter(limit);
            testRequests(limiter, limit);
            testRequests(limiter, limit);
        }
        System.out.println("ALL TESTS PASSED");
    }

    private static void testRequests(RateLimiter limiter, int limit)
            throws InterruptedException {
        for (int attempt = 0; attempt < 3; attempt++) {
            int allowed = runRequests(limiter);
            if (allowed == -1) {
                continue;
            }
            if (allowed != limit) {
                throw new AssertionError("Request limit failed");
            }
            System.out.println("PASS: limit=" + limit + ", allowed="
                    + allowed + ", rejected=" + (1000 - allowed));
            return;
        }
        throw new AssertionError("Test crossed the second boundary");
    }

    private static int runRequests(RateLimiter limiter)
            throws InterruptedException {
        AtomicInteger allowed = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        Thread[] threads = new Thread[20];

        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                try {
                    start.await();
                    for (int j = 0; j < 50; j++) {
                        if (limiter.allowRequest()) {
                            allowed.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            threads[i].start();
        }

        long second = waitForNextSecond();
        start.countDown();

        for (Thread thread : threads) {
            thread.join();
        }

        // Return -1 if requests crossed into another second.
        if (System.currentTimeMillis() / 1000 != second) {
            return -1;
        }
        return allowed.get();
    }

    private static long waitForNextSecond() throws InterruptedException {
        long second = System.currentTimeMillis() / 1000;
        while (System.currentTimeMillis() / 1000 == second) {
            Thread.sleep(1);
        }
        return System.currentTimeMillis() / 1000;
    }
}
