# Eshopbox Backend Engineering Test — Rate Limiter

A dependency-free Java implementation of a thread-safe rate limiter for external sales-channel API requests.

## Design

The limiter accepts a positive configurable limit N and exposes `boolean allowRequest()`. Each channel can use its own shared RateLimiter instance.

The implementation uses a fixed window aligned to Unix epoch seconds. It counts only accepted requests. On entering a new second, it resets the count. Once N requests have been accepted, further attempts return false immediately without waiting for the next second.

## Thread safety

`allowRequest()` is synchronized on the shared instance. Reading the time, resetting the window, checking the count and incrementing it all happen under the same monitor lock. Only one caller can perform these operations at a time.

The invariant is that the accepted count is between 0 and N for the active window. A successful request increments it only when it is less than N. A rejected request does not change the count. This prevents check-then-increment races, including concurrent calls at the start of a new window. No background thread is required.

Time and space complexity are O(1) per request, excluding lock contention. All callers for a channel must share the same limiter instance.

## Assumptions and trade-offs

- I interpret "current second" as a fixed clock second. Adjacent windows can admit up to 2N requests close together; if the API requires a rolling one-second limit, a sliding window would be more appropriate.
- The limiter is local to one JVM. A distributed service would require shared coordination across processes.
- N must be positive. If the system clock moves backward, requests are rejected until the clock reaches the last observed second again; previously consumed allowance is not restored.
- The return value represents permission at the decision time, not the later time an external API actually receives a request.
- Synchronization prioritizes simplicity and correctness; it serializes the short critical section and does not guarantee fairness among threads.

## Run

Requires JDK 21 (no Maven, frameworks or third-party libraries).

In IntelliJ IDEA, open the project, mark src as Sources Root if necessary, and run Main.java. Run RateLimiterTest.java separately to execute the test suite.

From the repository root (Windows PowerShell, macOS or Linux):

```sh
javac -d out src/com/eshopbox/ratelimiter/*.java
java -cp out com.eshopbox.ratelimiter.Main
java -cp out com.eshopbox.ratelimiter.RateLimiterTest
```

## Testing

The standalone tests cover sequential requests, exhausted limits, window resets, invalid configuration, independent instances and backward clock movement. An injectable clock makes tests deterministic. The concurrency suite uses 16 worker threads and a CountDownLatch to release the first group together, with 1,000 attempts per window for limits 1, 10 and 100 across ten windows each (30,000 attempts). Each window must accept exactly N requests. Failures throw AssertionError without requiring JVM assertion flags.

The demonstration uses the real clock, so its exact results may vary if it crosses a second boundary.
