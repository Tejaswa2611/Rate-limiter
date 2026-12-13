import limiter.RateLimiter;
import limiter.TokenBucketLimiter;
import simulation.RequestSimulator;

void main() {
    RateLimiter limiter = new TokenBucketLimiter(5, 2);
    RequestSimulator simulator = new RequestSimulator(limiter);

    simulator.sendBurst(8);
    simulator.pause(2000);
    simulator.sendBurst(3);
    simulator.printSummary();
}
