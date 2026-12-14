package limiter;

import java.util.ArrayDeque;
import java.util.Queue;

public class SlidingWindowLogLimiter implements RateLimiter {
    private static final double NANOS_PER_SECOND = 1_000_000_000L;
    final private Queue<Long> logQueue;
    final private int limit;
    final private double windowSizeSeconds;

    public SlidingWindowLogLimiter(int limit, double windowSizeSeconds) {
        this.limit = limit;
        this.windowSizeSeconds = windowSizeSeconds;
        logQueue = new ArrayDeque<>();
    }

    @Override
    public boolean allowRequest() {
        long now = System.nanoTime();
        while (!logQueue.isEmpty() && ((now - logQueue.peek()) / NANOS_PER_SECOND >= windowSizeSeconds)) {
            logQueue.poll();
        }
        if (logQueue.size() < limit) {
            logQueue.offer(now);
            return true;
        } else {
            return false;
        }

    }
}
