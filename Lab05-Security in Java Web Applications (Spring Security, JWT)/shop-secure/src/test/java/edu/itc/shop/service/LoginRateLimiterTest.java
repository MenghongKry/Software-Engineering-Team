package edu.itc.shop.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginRateLimiterTest {

    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-11-30T10:00:00Z"));
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now.get(); }
    };
    private final LoginRateLimiter limiter = new LoginRateLimiter(5, clock);

    @Test
    void sixthAttemptInAMinuteIsRejectedWithRetryAfter() {
        for (int i = 0; i < 5; i++) limiter.check("10.0.0.1", "alice");
        now.set(now.get().plusSeconds(20));
        assertThatThrownBy(() -> limiter.check("10.0.0.1", "alice"))
                .isInstanceOfSatisfying(RateLimitedException.class,
                        e -> assertThat(e.retryAfterSeconds()).isEqualTo(40));
    }

    @Test
    void sameUserFromManyIpsIsAlsoLimited() {
        for (int i = 0; i < 5; i++) limiter.check("10.0.0." + i, "alice");
        assertThatThrownBy(() -> limiter.check("10.0.0.99", "ALICE")).isInstanceOf(RateLimitedException.class);
    }

    @Test
    void windowResetsAfterAMinute() {
        for (int i = 0; i < 5; i++) limiter.check("10.0.0.1", "bob");
        now.set(now.get().plus(Duration.ofSeconds(61)));
        limiter.check("10.0.0.1", "bob");      // no exception
    }
}
