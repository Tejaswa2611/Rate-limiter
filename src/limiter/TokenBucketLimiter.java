package limiter;

public class TokenBucketLimiter implements RateLimiter {

    private final int capacity;
    private final double refillRate; // tokens per second
    private double tokens;
    private long lastRefillTime;     // nanoseconds, from System.nanoTime()

    public TokenBucketLimiter(int capacity, double refillRate) {
        this.capacity = capacity;
        this.refillRate = refillRate;
        this.tokens = capacity;
        this.lastRefillTime = System.nanoTime();
    }

    @Override
    public boolean allowRequest() {
        refill();

        if (tokens >= 1) {
            tokens--;
            return true;
        }
        return false;
    }

    private void refill() {
        long now = System.nanoTime();
        double secondsElapsed = (now - lastRefillTime) / 1_000_000_000.0;

        tokens = Math.min(capacity, tokens + secondsElapsed * refillRate);
        lastRefillTime = now;
    }
}
