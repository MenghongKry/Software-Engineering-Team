package edu.itc.shop.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserAccountLockoutTest {

    private static final Duration LOCK = Duration.ofMinutes(15);
    private final Instant t0 = Instant.parse("2026-11-30T10:00:00Z");

    @Test
    void fifthConsecutiveFailureLocksFor15Minutes() {
        UserAccount u = new UserAccount("carol", "{bcrypt}x", Set.of(Role.CUSTOMER));
        for (int i = 1; i <= 4; i++) assertThat(u.registerFailure(t0, 5, LOCK)).isFalse();
        assertThat(u.registerFailure(t0, 5, LOCK)).isTrue();
        assertThat(u.isLocked(t0.plus(Duration.ofMinutes(14)))).isTrue();
        assertThat(u.isLocked(t0.plus(Duration.ofMinutes(15)))).isFalse();
    }

    @Test
    void successResetsTheCounter() {
        UserAccount u = new UserAccount("dave", "{bcrypt}x", Set.of(Role.CUSTOMER));
        for (int i = 0; i < 4; i++) u.registerFailure(t0, 5, LOCK);
        u.registerSuccess();
        assertThat(u.getFailedAttempts()).isZero();
        assertThat(u.registerFailure(t0, 5, LOCK)).isFalse();
    }

    @Test
    void toStringNeverShowsTheHash() {
        assertThat(new UserAccount("erin", "{bcrypt}$2a$10$secret", Set.of(Role.CUSTOMER)).toString())
                .doesNotContain("bcrypt");
    }
}
