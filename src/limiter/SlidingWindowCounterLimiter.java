package limiter;

public class SlidingWindowCounterLimiter implements RateLimiter {

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final int limit;
    private final long windowSizeNanos;
    private int previousWindowCount;
    private int currentWindowCount;
    private long currentWindowStartNanos;

    public SlidingWindowCounterLimiter(int limit, double windowSizeSeconds) {
        this.limit = limit;
        this.windowSizeNanos = (long) (windowSizeSeconds * NANOS_PER_SECOND);
        this.currentWindowStartNanos = System.nanoTime();
        this.previousWindowCount = 0;
        this.currentWindowCount = 0;
    }

    @Override
    public boolean allowRequest() {
        long now = System.nanoTime();
        moveWindow(now);

        if (estimateCount(now) < limit) {
            currentWindowCount++;
            return true;
        }
        return false;
    }

    // Moves to the window that contains now, if the current one is over.
    private void moveWindow(long now) {
        long windowsPassed = (now - currentWindowStartNanos) / windowSizeNanos; // zero for same window

        if (windowsPassed == 0) { // same window
            return;
        }

        // After 2 or more windows has passed then previous contribution is 0
        if(windowsPassed == 1){
            previousWindowCount = currentWindowCount;
        }else{
            previousWindowCount = 0;
        }
        currentWindowCount = 0;
        currentWindowStartNanos += windowsPassed * windowSizeNanos;
    }

   // Current count plus the share of the previous window
    private double estimateCount(long now) {
        double currentWindowPercent = (double) (now - currentWindowStartNanos) / windowSizeNanos;
        return currentWindowCount + (1 - currentWindowPercent) * previousWindowCount;// currentWindowCount if same window
    }
}

//currentWindowCount = 1
//previousWindowCount = 1
//CurrentWindowStart = 11

//1-1
//2-1
//3-1
//4-2
//5- rejected
//6-1
//7,8,9,10- X
//11-1
//30-1