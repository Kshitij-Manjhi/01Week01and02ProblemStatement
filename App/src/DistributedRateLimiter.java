import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class DistributedRateLimiter {

    static class TokenBucket {
        private final int maxTokens;
        private final int refillTokensPerHour;
        private AtomicInteger tokens;
        private volatile long lastRefillTimeMs;

        public TokenBucket(int maxTokens, int refillTokensPerHour) {
            this.maxTokens = maxTokens;
            this.refillTokensPerHour = refillTokensPerHour;
            this.tokens = new AtomicInteger(maxTokens);
            this.lastRefillTimeMs = System.currentTimeMillis();
        }

        private synchronized void refill() {
            long now = System.currentTimeMillis();
            long elapsedMs = now - lastRefillTimeMs;
            if (elapsedMs <= 0) return;

            double tokensToAdd = (elapsedMs / 3600000.0) * refillTokensPerHour;
            if (tokensToAdd >= 1) {
                int newTokens = Math.min(maxTokens, tokens.get() + (int) tokensToAdd);
                tokens.set(newTokens);
                lastRefillTimeMs = now;
            }
        }

        public boolean allowRequest() {
            refill();
            while (true) {
                int current = tokens.get();
                if (current <= 0) return false;
                if (tokens.compareAndSet(current, current - 1)) return true;
            }
        }

        public int getRemainingTokens() {
            refill();
            return tokens.get();
        }

        public int getUsedTokens() {
            refill();
            return maxTokens - tokens.get();
        }

        public long getResetEpochSeconds() {
            return (lastRefillTimeMs + 3600000) / 1000;
        }
    }

    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    private final int LIMIT = 1000;
    private final int REFILL_PER_HOUR = 1000;

    public String checkRateLimit(String clientId) {
        TokenBucket bucket = buckets.computeIfAbsent(
                clientId,
                id -> new TokenBucket(LIMIT, REFILL_PER_HOUR)
        );

        if (bucket.allowRequest()) {
            int remaining = bucket.getRemainingTokens();
            return "Allowed (" + remaining + " requests remaining)";
        } else {
            long retryAfter = bucket.getResetEpochSeconds() - (System.currentTimeMillis() / 1000);
            return "Denied (0 requests remaining, retry after " + retryAfter + "s)";
        }
    }

    public String getRateLimitStatus(String clientId) {
        TokenBucket bucket = buckets.get(clientId);
        if (bucket == null) return "{used: 0, limit: " + LIMIT + ", reset: 0}";

        int used = bucket.getUsedTokens();
        long reset = bucket.getResetEpochSeconds();
        return "{used: " + used + ", limit: " + LIMIT + ", reset: " + reset + "}";
    }

    public static void main(String[] args) {
        DistributedRateLimiter limiter = new DistributedRateLimiter();

        String client = "abc123";

        System.out.println(limiter.checkRateLimit(client));
        System.out.println(limiter.checkRateLimit(client));
        System.out.println(limiter.getRateLimitStatus(client));
    }
}