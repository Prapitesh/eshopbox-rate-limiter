# Eshopbox Rate Limiter

This project limits the number of requests allowed per second using Java.

## How it works

- Set the maximum number of requests when creating a RateLimiter object.
- allowRequest() returns true if a request is allowed and false if the limit is reached.
- The count starts from zero in each new second.

For example, if the limit is 5, only 5 requests can be allowed in the same clock second. The next second has its own limit.

## Thread safety

All threads use the same RateLimiter object. The synchronized keyword allows only one thread at a time to check and update the count. This prevents extra requests from being allowed.

## How to run

Open the project in IntelliJ IDEA using Java 21.

- Run Main.java to see how the rate limiter works.
- Run RateLimiterTest.java to test it with multiple threads.

No extra libraries are needed.
