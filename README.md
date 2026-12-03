# Eshopbox Rate Limiter

This project limits the number of requests allowed per second using Java.

## How it works

The limit is set when a RateLimiter object is created. The allowRequest() method returns true if a request is allowed and false if the limit is reached. The count resets when a new second starts.

## Thread safety

All threads use the same RateLimiter object. The synchronized keyword allows only one thread at a time to check and update the count. This prevents extra requests from being allowed in the same second.

## Assumptions

- The limit must be greater than zero.
- Requests are counted separately in each clock second. Requests just before and after a new second can be allowed close together.
- If the system clock goes backwards, requests are rejected until the clock catches up.
- The rate limiter works within one running Java application.

## How to run

Open the project in IntelliJ IDEA using Java 21. No extra libraries are needed.

- Run Main.java to see how requests are allowed or rejected.
- Run RateLimiterTest.java to check that the limit works when multiple threads send requests.

Both programs were tested successfully.
