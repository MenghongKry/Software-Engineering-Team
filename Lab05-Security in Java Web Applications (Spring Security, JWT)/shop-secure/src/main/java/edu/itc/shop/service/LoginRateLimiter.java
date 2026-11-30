package edu.itc.shop.service;

import edu.itc.shop.config.SecurityProps;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window rate limit for POST /api/auth/login: at most N attempts per minute per client IP
 * AND per username (both counters must have room). Successful attempts count too: the limit is
 * about request volume, the lockout (LockoutListener) is about wrong passwords.
 *
 * <p>In-memory, so it is per instance; with several instances it would move to Redis/Bucket4j.
 */
@Component
public class LoginRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int limit;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public LoginRateLimiter(SecurityProps props) {
        this(props.loginAttemptsPerMinute(), Clock.systemUTC());
    }

    LoginRateLimiter(int limit, Clock clock) {
        this.limit = limit;
        this.clock = clock;
    }

    private record Window(Instant start, int count) {}

    /** Counts one attempt for this IP and username, or throws RateLimitedException with Retry-After seconds. */
    public void check(String ip, String username) {
        Instant now = clock.instant();
        evictExpired(now);
        long retryIp = hit("ip:" + ip, now);
        long retryUser = hit("user:" + username.toLowerCase(), now);
        long retry = Math.max(retryIp, retryUser);
        if (retry > 0) throw new RateLimitedException(retry);
    }

    /** @return 0 if allowed, otherwise seconds until the window of this key resets. */
    private long hit(String key, Instant now) {
        Window w = windows.compute(key, (k, old) ->
                (old == null || !now.isBefore(old.start().plus(WINDOW)))
                        ? new Window(now, 1)
                        : new Window(old.start(), old.count() + 1));
        if (w.count() <= limit) return 0;
        long seconds = Duration.between(now, w.start().plus(WINDOW)).toSeconds();
        return Math.max(1, seconds);
    }

    private void evictExpired(Instant now) {
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> !now.isBefore(e.getValue().start().plus(WINDOW)));
        }
    }

    /** For tests: start every test with empty counters. */
    public void reset() {
        windows.clear();
    }
}
