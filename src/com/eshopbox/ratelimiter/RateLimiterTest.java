package com.eshopbox.ratelimiter;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class RateLimiterTest {
    public static void main(String[] args) throws InterruptedException {
        for (int limit : new int[]{1, 10, 100}) {
            RateLimiter limiter = new RateLimiter(limit);
            testWindow(limiter, limit);
            testWindow(limiter, limit);
        }

        try {
            new RateLimiter(0);
            throw new AssertionError("Zero limit was accepted");
        } catch (IllegalArgumentException expected) {
            System.out.println("PASS: invalid limit");
        }

        System.out.println("ALL TESTS PASSED");
    }

    private static void testWindow(RateLimiter limiter, int limit)
            throws InterruptedException {
        for (int attempt = 0; attempt < 3; attempt++) {
            AtomicInteger allowed = new AtomicInteger();
            CountDownLatch start = new CountDownLatch(1);
            Thread[] threads = new Thread[20];

            for (int i = 0; i < threads.length; i++) {
                threads[i] = new Thread(() -> {
                    try {
                        start.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }

                    for (int j = 0; j < 50; j++) {
                        if (limiter.allowRequest()) {
                            allowed.incrementAndGet();
                        }
                    }
                });
                threads[i].start();
            }

            // Start at a fresh second to give all threads the same window.
            long previousSecond = System.currentTimeMillis() / 1000;
            while (System.currentTimeMillis() / 1000 == previousSecond) {
                Thread.sleep(2);
            }

            long second = System.currentTimeMillis() / 1000;
            start.countDown();

            for (Thread thread : threads) {
                thread.join();
            }

            // Retry if the machine was too slow to finish in one second.
            if (System.currentTimeMillis() / 1000 != second) {
                continue;
            }

            if (allowed.get() != limit) {
                throw new AssertionError("Expected " + limit
                        + ", got " + allowed.get());
            }

            System.out.println("PASS: limit=" + limit
                    + ", allowed=" + allowed.get()
                    + ", rejected=" + (1000 - allowed.get()));
            return;
        }

        throw new AssertionError("Could not finish test within one second");
    }
}
