package simulation;

import limiter.RateLimiter;

/**
 * Pretends to be clients sending requests to a server.
 * Each call to limiter.allowRequest() = one request hitting the server.
 */
public class RequestSimulator {

    private final RateLimiter limiter;
    private final long startTime;
    private int allowedCount;
    private int rejectedCount;

    public RequestSimulator(RateLimiter limiter) {
        this.limiter = limiter;
        this.startTime = System.currentTimeMillis();
    }

    /** Fires `count` requests back-to-back with no gap (a traffic spike). */
    public void sendBurst(int count) {
        for (int i = 1; i <= count; i++) {
            sendOne(i);
        }
    }

    /** Sends nothing for `millis` ms, so the limiter can recover. */
    public void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** One request: ask the limiter, update counters, print the result with elapsed time. */
    private void sendOne(int requestNumber) {
        boolean allowed = limiter.allowRequest();
        long elapsed = System.currentTimeMillis() - startTime;

        if (allowed) {
            allowedCount++;
            System.out.println(elapsed + "ms: Request " + requestNumber + " ALLOWED");
        } else {
            rejectedCount++;
            System.out.println(elapsed + "ms: Request " + requestNumber + " REJECTED");
        }
    }

    public void sendSteady(long durationSec, long intervalSec, int requestsPerInterval ) {
//        for(int i = 0; i < duration; i++) {
//            sendBurst(requestNumberPerSecond);
//            pause(delaySec*1000);
//        }
        long endTime = System.currentTimeMillis() + durationSec*1000;
        while(System.currentTimeMillis() < endTime) {
            sendBurst(requestsPerInterval);
            pause(intervalSec*1000);
        }

    }

    public void printSummary() {
        System.out.println("Allowed: " + allowedCount);
        System.out.println("Rejected: " + rejectedCount);
    }
}
