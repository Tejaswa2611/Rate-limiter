import limiter.FixedWindowLimiter;
import limiter.RateLimiter;
import limiter.SlidingWindowLogLimiter;
import simulation.RequestSimulator;

void main() {
//    RateLimiter limiter = new FixedWindowLimiter(5, 5);
    RateLimiter limiter = new SlidingWindowLogLimiter(5,7);
    RequestSimulator simulator = new RequestSimulator(limiter);

    simulator.sendBurst(2);
    simulator.pause(3000);
    simulator.sendBurst(3);
    simulator.pause(2500);
    simulator.sendBurst(5);
    simulator.printSummary();
}
