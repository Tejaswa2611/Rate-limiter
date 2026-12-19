import limiter.RateLimiter;
import limiter.SlidingWindowCounterLimiter;
import simulation.RequestSimulator;

void main() {
    RateLimiter limiter = new SlidingWindowCounterLimiter(5, 5);
    RequestSimulator simulator = new RequestSimulator(limiter);

//    simulator.pause(4900);
//    simulator.sendBurst(5);
//    simulator.pause(200);
//    simulator.sendBurst(5);
//    simulator.printSummary();
    simulator.sendSteady(10,1,2);
    simulator.printSummary();
}
