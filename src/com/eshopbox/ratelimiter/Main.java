package com.eshopbox.ratelimiter;

public class Main {
    public static void main(String[] args) {
        RateLimiter limiter = new RateLimiter(5);
        for (int i = 1; i <= 8; i++) {
            System.out.printf("Request %d: %s%n", i,
                    limiter.allowRequest() ? "ALLOWED" : "REJECTED");
        }
    }
}
