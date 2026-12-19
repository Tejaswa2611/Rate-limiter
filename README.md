# Rate Limiter

Four rate limiting algorithms in plain Java, with a simulator for sending test traffic to them.

A rate limiter controls how many requests a client can make in a given time. It protects a server from being overloaded by traffic spikes or abuse. Each limiter here implements one method:

```java
public interface RateLimiter {
    boolean allowRequest();
}
```

It returns `true` if the request may go through and `false` if it should be rejected.

## Algorithms

| Algorithm | Class | Memory | Best for |
|---|---|---|---|
| [Token bucket](#token-bucket) | `TokenBucketLimiter` | Constant | Allowing short bursts while keeping a steady average rate |
| [Fixed window](#fixed-window) | `FixedWindowLimiter` | Constant | The simplest possible limit |
| [Sliding window log](#sliding-window-log) | `SlidingWindowLogLimiter` | One timestamp per allowed request | An exact limit over any period |
| [Sliding window counter](#sliding-window-counter) | `SlidingWindowCounterLimiter` | Constant | A close estimate of a sliding window, using little memory |

### Token bucket

```java
new TokenBucketLimiter(capacity, refillRate) // refillRate is tokens per second
```

Picture a bucket of tokens. It starts full, and each request uses one token. Tokens are added back at a steady rate, up to the bucket's capacity. A request that finds no whole token is rejected.

There is no background thread. Each request works out how many tokens to add from the time since the previous one:

```
tokens = min(capacity, tokens + secondsElapsed × refillRate)
```

```mermaid
flowchart TD
    A[Request arrives] --> B["Add tokens for the time since the last request, up to capacity"]
    B --> C{"At least 1 token?"}
    C -- Yes --> D[Remove 1 token]
    D --> E([Allowed])
    C -- No --> F([Rejected])
```

**Trade-off:** a full bucket lets a burst of up to `capacity` requests through at once, while the refill rate keeps the long-term average in check.

### Fixed window

```java
new FixedWindowLimiter(limit, windowSizeSeconds)
```

Time is split into windows of equal length. Requests in the current window are counted, and once the count reaches the limit, the rest are rejected. The first request after the window ends starts a new one with a count of 0.

```mermaid
flowchart TD
    A[Request arrives] --> B{"Has the current window ended?"}
    B -- Yes --> C[Start a new window with count 0]
    B -- No --> D{"count < limit?"}
    C --> D
    D -- Yes --> E[Add 1 to count]
    E --> F([Allowed])
    D -- No --> G([Rejected])
```

**Trade-off:** it's simple and cheap, but has a **boundary problem**. A client can send a full limit at the end of one window and another full limit at the start of the next, getting up to twice the limit through in a short time.

### Sliding window log

```java
new SlidingWindowLogLimiter(limit, windowSizeSeconds)
```

The time of every allowed request is kept in a queue, oldest first. When a request arrives, timestamps older than one window are removed from the front. The request is allowed if fewer than `limit` timestamps remain.

```mermaid
flowchart TD
    A[Request arrives] --> B{"Is the oldest timestamp older than one window?"}
    B -- Yes --> C[Remove it from the queue]
    C --> B
    B -- "No, or queue empty" --> D{"Queue size < limit?"}
    D -- Yes --> E[Add the current time to the queue]
    E --> F([Allowed])
    D -- No --> G([Rejected])
```

**Trade-off:** it's exact, because no period of one window length can contain more than `limit` allowed requests. However, it stores up to `limit` timestamps, which uses more memory as the limit grows.

### Sliding window counter

```java
new SlidingWindowCounterLimiter(limit, windowSizeSeconds)
```

This keeps only two counts: one for the current window and one for the previous window. It estimates how many requests fall within the last window length by counting part of the previous window, based on how much of it still overlaps:

```
estimate = currentCount + previousCount × (1 − fraction of the current window that has passed)
```

For example, 30% into the current window, 70% of the previous window's count is included. If two or more windows pass without a request, the previous count is reset to 0.

```mermaid
flowchart TD
    A[Request arrives] --> B{"How many windows have passed?"}
    B -- None --> E
    B -- One --> C["previousCount = currentCount, currentCount = 0"]
    B -- "Two or more" --> D["previousCount = 0, currentCount = 0"]
    C --> E["Work out the estimate"]
    D --> E
    E --> F{"estimate < limit?"}
    F -- Yes --> G[Add 1 to currentCount]
    G --> H([Allowed])
    F -- No --> I([Rejected])
```

**Trade-off:** it avoids most of the fixed window's boundary problem with constant memory. The result is an estimate, because it assumes the previous window's requests were spread evenly.

## Request simulator

`RequestSimulator` acts as clients sending requests to a server. Each request calls the limiter's `allowRequest()` and prints whether it was allowed or rejected, along with the time since the simulator started.

| Method | What it does |
|---|---|
| `sendBurst(count)` | Sends `count` requests at once, like a traffic spike |
| `sendSteady(durationSec, intervalSec, requestsPerInterval)` | Sends `requestsPerInterval` requests every `intervalSec` seconds, for `durationSec` seconds |
| `pause(millis)` | Sends nothing for a while, so the limiter can recover |
| `printSummary()` | Prints the total number of allowed and rejected requests |

```java
RateLimiter limiter = new SlidingWindowCounterLimiter(5, 5);
RequestSimulator simulator = new RequestSimulator(limiter);

simulator.sendBurst(8);
simulator.pause(2000);
simulator.sendSteady(10, 1, 2);
simulator.printSummary();
```

`FakeAllow` is a limiter that allows every request, which is useful for testing the simulator on its own.

## Run it

You need **JDK 25 or newer**, because `Main.java` uses a compact source file (`void main()` without a class).

```bash
git clone https://github.com/Tejaswa2611/Rate-limiter.git
cd Rate-limiter
javac -d out $(find src -name "*.java")
java -cp out Main
```

Or open the project in IntelliJ IDEA and run `Main.java`. To try a different limiter or traffic pattern, edit `Main.java`.

## Project structure

```
src/
├── Main.java                             Runs the simulation
├── limiter/
│   ├── RateLimiter.java                  Interface for all limiters
│   ├── TokenBucketLimiter.java           Token bucket
│   ├── FixedWindowLimiter.java           Fixed window
│   ├── SlidingWindowLogLimiter.java      Sliding window log
│   ├── SlidingWindowCounterLimiter.java  Sliding window counter
│   └── FakeAllow.java                    Allows everything, for testing
└── simulation/
    └── RequestSimulator.java             Sends test traffic and prints results
```

To add another algorithm, implement `RateLimiter` and pass it to `RequestSimulator`.
