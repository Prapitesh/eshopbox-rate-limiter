# Eshopbox Rate Limiter

A Core Java rate limiter that allows at most N requests per fixed second.

## How it works

Each channel shares one RateLimiter object. The method allowRequest() returns true if a request is allowed and false if the limit is reached. The counter resets when the next second starts.

The method is synchronized so only one thread can check the time, reset the count and increment it at a time. This prevents two threads from consuming the same remaining allowance.

Time and space complexity are O(1), excluding time waiting for the lock.

## Assumptions

I use fixed clock seconds, not a rolling 1,000 ms window. Requests near a second boundary can therefore arrive in a burst. If the clock moves backwards, the limiter rejects requests until it catches up. The limiter is shared within one JVM, not across servers.

## Run

Requires Java (tested on JDK 21). No external dependencies.

```sh
javac -d out src/com/eshopbox/ratelimiter/*.java
java -cp out com.eshopbox.ratelimiter.Main
java -cp out com.eshopbox.ratelimiter.RateLimiterTest
```

In IntelliJ, run Main.java for a simple demonstration with a limit of 5 and 10 requests. If all requests occur in the same second, the first five return true and the rest return false.

Run RateLimiterTest.java to test concurrency. The test uses 20 threads making 1,000 total requests in each of two fresh seconds for limits 1, 10 and 100. It checks that exactly the configured number is allowed in each window. It retries if a test crosses a second boundary.
