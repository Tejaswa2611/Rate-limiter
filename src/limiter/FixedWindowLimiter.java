package limiter;

public class FixedWindowLimiter implements RateLimiter {

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final int limit;
    private final int windowSizeSeconds;
    private int count;
    private long windowStartNanos;

    public FixedWindowLimiter(int limit, int windowSizeSeconds) {
        this.limit = limit;
        this.windowSizeSeconds = windowSizeSeconds;
        this.windowStartNanos = System.nanoTime();
    }

    @Override
    public boolean allowRequest() {
        resetWindowIfExpired();

        if (count < limit) {
            count++;
            return true;
        }
        return false;
    }

    /** Starts a new window with a count of 0 if the current one is over. */
    private void resetWindowIfExpired() {
        long now = System.nanoTime();
        double secondsElapsed = (now - windowStartNanos) / NANOS_PER_SECOND;

        if (secondsElapsed >= windowSizeSeconds) {
            count = 0;
            windowStartNanos = now;
        }
    }
}
