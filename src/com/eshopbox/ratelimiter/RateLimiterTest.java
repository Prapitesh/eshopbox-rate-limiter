package com.eshopbox.ratelimiter;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class RateLimiterTest {
    public static void main(String[] args) throws InterruptedException {
        for (int limit : new int[]{1, 10, 100}) {
            RateLimiter limiter = new RateLimiter(limit);
            for (int i = 0; i < 2; i++) {
                testRequests(limiter, limit);
            }
        }
        System.out.println("ALL TESTS PASSED");
    }

    private static void testRequests(RateLimiter limiter, int limit)
            throws InterruptedException {
        for (int attempt = 0; attempt < 3; attempt++) {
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

            // Wait for a new second before starting the requests.
            long second = System.currentTimeMillis() / 1000;
            while (System.currentTimeMillis() / 1000 == second) {
                Thread.sleep(1);
            }
            second = System.currentTimeMillis() / 1000;
            start.countDown();

            for (Thread thread : threads) {
                thread.join();
            }

            // Repeat if the test took more than one clock second.
            if (System.currentTimeMillis() / 1000 != second) {
                continue;
            }
            if (allowed.get() != limit) {
                throw new AssertionError("Request limit failed");
            }
            System.out.println("PASS: limit=" + limit + ", allowed="
                    + allowed.get() + ", rejected=" + (1000 - allowed.get()));
            return;
        }
        throw new AssertionError("Test crossed the second boundary");
    }
}
