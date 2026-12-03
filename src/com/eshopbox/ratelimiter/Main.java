package com.eshopbox.ratelimiter;

public class Main {
    public static void main(String[] args) {
        RateLimiter limiter = new RateLimiter(5);
        for (int i = 1; i <= 10; i++) {
            System.out.println("Request " + i + ": " + limiter.allowRequest());
        }
    }
}
