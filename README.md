# Rate Limiter

Four rate limiting algorithms in plain Java, with a small simulator that shows how each one handles bursts of traffic.

A rate limiter controls how many requests a client can make in a given time. It protects a server from being overloaded by traffic spikes or abuse.

## Algorithms

| Algorithm | Class | Memory per limiter | Main trade-off |
|---|---|---|---|
| Token bucket | `TokenBucketLimiter` | Constant | Allows short bursts while holding a steady average rate |
| Fixed window | `FixedWindowLimiter` | Constant | Simplest, but can allow up to twice the limit around a window boundary |
| Sliding window counter | `SlidingWindowCounterLimiter` | Constant | Close to a true sliding window with two counters, but the result is an estimate |
| Sliding window log | `SlidingWindowLogLimiter` | Up to one timestamp per allowed request | Exact, but uses more memory as the limit grows |

### Token bucket

The bucket starts full, and each request uses one token. Tokens are added back at a steady rate, up to the bucket's capacity. If no whole token is left, the request is rejected.

There is no background thread. Each request works out how many tokens to add from the time since the previous one:

```
tokens = min(capacity, tokens + secondsElapsed * refillRate)
```

### Fixed window

Requests are counted within a window of time. Once the count reaches the limit, requests are rejected until the window ends. The first request after that starts a new window with a count of 0.

### Sliding window counter

This keeps a count for the current window and the previous one. It estimates how many requests fall in the last window length by counting part of the previous window, based on how much of it still overlaps:

```
estimate = currentCount + previousCount * (1 - fractionOfCurrentWindowPassed)
```

A request is allowed if the estimate is below the limit. This avoids most of the fixed window's boundary problem without storing every timestamp. If two or more windows pass with no requests, the previous count is reset to 0.

### Sliding window log

The time of each allowed request is kept in a queue. For every new request, timestamps older than the window are removed, and the request is allowed if fewer than `limit` remain. No period of one window length can ever contain more than `limit` allowed requests.

```mermaid
flowchart LR
    A[Request arrives] --> B[Remove expired timestamps]
    B --> C{Fewer than limit left?}
    C -- Yes --> D[Save timestamp]
    D --> E[Allowed]
    C -- No --> F[Rejected]
```

## Same traffic, different results

Each limiter was set to about 5 requests per 5 seconds and given the same traffic: 5 requests at 4.0s, then 5 more at 5.5s.

| Limiter | Burst at 4.0s | Burst at 5.5s | Total allowed |
|---|---|---|---|
| `FixedWindowLimiter(5, 5)` | 5 allowed | 5 allowed | **10** |
| `TokenBucketLimiter(5, 1)` | 5 allowed | 1 allowed | **6** |
| `SlidingWindowCounterLimiter(5, 5)` | 5 allowed | 1 allowed | **6** |
| `SlidingWindowLogLimiter(5, 5)` | 5 allowed | 0 allowed | **5** |

- **Fixed window** let 10 requests through in 1.5 seconds, because a new window began between the bursts.
- **Token bucket** had refilled one whole token by the second burst.
- **Sliding window counter** was 10% into a new window at 5.5s, so it counted 90% of the previous 5 requests. That's an estimate of 4.5, leaving room for 1 more.
- **Sliding window log** rejected the second burst, because the first 5 requests were still inside the last 5 seconds.

## Run it

You need **JDK 25 or newer**, because `Main.java` uses a compact source file (`void main()` without a class).

```bash
git clone https://github.com/Tejaswa2611/Rate-limiter.git
cd Rate-limiter
javac -d out $(find src -name "*.java")
java -cp out Main
```

Or open the project in IntelliJ IDEA and run `Main.java`.

The demo uses `SlidingWindowCounterLimiter(5, 5)`, which allows about 5 requests per 5 seconds. It sends 2 requests every second for 10 seconds:

```
0ms: Request 1 ALLOWED
3ms: Request 2 ALLOWED
1005ms: Request 1 ALLOWED
1005ms: Request 2 ALLOWED
2010ms: Request 1 ALLOWED
2010ms: Request 2 REJECTED
3016ms: Request 1 REJECTED
3016ms: Request 2 REJECTED
4016ms: Request 1 REJECTED
4017ms: Request 2 REJECTED
5021ms: Request 1 ALLOWED
5021ms: Request 2 REJECTED
6026ms: Request 1 ALLOWED
6026ms: Request 2 REJECTED
7030ms: Request 1 ALLOWED
7031ms: Request 2 REJECTED
8033ms: Request 1 ALLOWED
8033ms: Request 2 REJECTED
9037ms: Request 1 ALLOWED
9037ms: Request 2 REJECTED
Allowed: 10
Rejected: 10
```

The first 5 requests fill the limit, so everything is rejected until a new window starts at 5 seconds. After that, the previous window's share shrinks as time passes, which leaves room for about 1 request per second.

Exact timings vary between runs. To try another algorithm, change the limiter created in `Main.java`.

## Use it in code

```java
RateLimiter limiter = new SlidingWindowCounterLimiter(5, 5);  // limit, window in seconds
// or: new SlidingWindowLogLimiter(5, 7)                    // limit, window in seconds
// or: new FixedWindowLimiter(5, 5)                         // limit, window in seconds
// or: new TokenBucketLimiter(5, 2)                         // limit, tokens per second

if (limiter.allowRequest()) {
    // handle the request
} else {
    // reject it, for example with HTTP 429 Too Many Requests
}
```

## Project structure

```
src/
├── Main.java                             Runs the demo
├── limiter/
│   ├── RateLimiter.java                  Interface for all limiters
│   ├── TokenBucketLimiter.java           Token bucket
│   ├── FixedWindowLimiter.java           Fixed window
│   ├── SlidingWindowCounterLimiter.java  Sliding window counter
│   ├── SlidingWindowLogLimiter.java      Sliding window log
│   └── FakeAllow.java                    Allows everything, for testing
└── simulation/
    └── RequestSimulator.java             Sends bursts or steady traffic and prints results
```

To add another algorithm, implement `RateLimiter` and pass it to `RequestSimulator`.

## Limitations

- **Not thread-safe:** `allowRequest()` isn't synchronized, so one limiter shouldn't be shared between threads yet.
- **One limit per limiter:** there is no separate limit for each user or IP address.
- **In memory only:** limits aren't shared between servers and reset on restart.

## Possible next steps

- Add a leaky bucket limiter
- Make the limiters thread-safe
- Add per-client limits
- Add unit tests with a controllable clock
