# Rate Limiter

A token bucket rate limiter in plain Java, with a small simulator that shows it handling bursts of traffic.

A rate limiter controls how many requests a client can make in a given time. It protects a server from being overloaded by traffic spikes or abuse.

## How it works

Picture a bucket that holds a fixed number of tokens:

- The bucket starts full.
- Each request uses one token. If no whole token is left, the request is rejected.
- Tokens are added back at a steady rate, up to the bucket's capacity.

This allows short bursts while limiting the average rate over time.

```mermaid
flowchart LR
    A[Request arrives] --> B[Refill tokens for time passed]
    B --> C{At least 1 token?}
    C -- Yes --> D[Use 1 token]
    D --> E[Allowed]
    C -- No --> F[Rejected]
```

There is no background thread. Each request works out how many tokens to add from the time since the previous one:

```
tokens = min(capacity, tokens + secondsElapsed * refillRate)
```

Time is measured with `System.nanoTime()`, so changes to the system clock don't affect the limiter.

## Run it

You need **JDK 25 or newer**, because `Main.java` uses a compact source file (`void main()` without a class).

```bash
git clone https://github.com/Tejaswa2611/Rate-limiter.git
cd Rate-limiter
javac -d out $(find src -name "*.java")
java -cp out Main
```

Or open the project in IntelliJ IDEA and run `Main.java`.

## Example

The demo uses a bucket of 5 tokens that refills at 2 tokens per second. It sends 8 requests at once, waits 2 seconds, then sends 3 more:

```
0ms: Request 1 ALLOWED
4ms: Request 2 ALLOWED
4ms: Request 3 ALLOWED
4ms: Request 4 ALLOWED
4ms: Request 5 ALLOWED
4ms: Request 6 REJECTED
4ms: Request 7 REJECTED
4ms: Request 8 REJECTED
2009ms: Request 1 ALLOWED
2010ms: Request 2 ALLOWED
2010ms: Request 3 ALLOWED
```

The first 5 requests empty the bucket, so the next 3 are rejected. About 4 tokens return during the wait, which is enough for the second burst. Exact timings vary between runs.

The program then prints a short summary of the counts.

## Use it in code

```java
RateLimiter limiter = new TokenBucketLimiter(5, 2); // capacity, tokens per second

if (limiter.allowRequest()) {
    // handle the request
} else {
    // reject it, for example with HTTP 429 Too Many Requests
}
```

## Project structure

```
src/
├── Main.java                     Runs the demo
├── limiter/
│   ├── RateLimiter.java          Interface for all limiters
│   ├── TokenBucketLimiter.java   Token bucket implementation
│   └── FakeAllow.java            Allows everything, for testing
└── simulation/
    └── RequestSimulator.java     Sends bursts and prints results
```

To add another algorithm, implement `RateLimiter` and pass it to `RequestSimulator`.

## Limitations

- **Not thread-safe:** `allowRequest()` isn't synchronized, so one limiter shouldn't be shared between threads yet.
- **One bucket per limiter:** there is no separate limit for each user or IP address.
- **In memory only:** limits aren't shared between servers and reset on restart.

## Possible next steps

- Make the limiter thread-safe
- Add per-client limits
- Add fixed window, sliding window and leaky bucket limiters
- Add unit tests with a controllable clock
