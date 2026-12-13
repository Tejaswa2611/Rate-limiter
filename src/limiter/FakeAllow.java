package limiter;

// For testing
public class FakeAllow implements RateLimiter {

    @Override
    public boolean allowRequest() {
        return true;
    }
}
