import limiter.FixedWindowLimiter;
import limiter.RateLimiter;
import simulation.RequestSimulator;

void main() {
    RateLimiter limiter = new FixedWindowLimiter(5, 5);
    RequestSimulator simulator = new RequestSimulator(limiter);

    simulator.sendBurst(8);
    simulator.pause(6000);
    simulator.sendBurst(3);
    simulator.sendBurst(1);
    simulator.sendBurst(1);
    simulator.sendBurst(1);
    simulator.sendBurst(1);
    simulator.sendBurst(1);
    simulator.printSummary();
}
