package com.swapanbhowmik.myblog.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RateLimiterTest {
    private final MovableClock clock = new MovableClock();
    private final RateLimiter limiter = new RateLimiter(2, Duration.ofMinutes(10), clock);

    @Test
    void blocksAKeyThatUsedItsAllowance() {
        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isFalse();
        assertThat(limiter.tryAcquire("b")).isTrue();
    }

    @Test
    void allowsAgainOnceTheWindowPasses() {
        limiter.tryAcquire("a");
        limiter.tryAcquire("a");
        clock.now = clock.now.plus(Duration.ofMinutes(10));
        assertThat(limiter.tryAcquire("a")).isTrue();
    }

    @Test
    void resetClearsTheCount() {
        limiter.tryAcquire("a");
        limiter.tryAcquire("a");
        limiter.reset("a");
        assertThat(limiter.isExhausted("a")).isFalse();
    }

    private static final class MovableClock extends Clock {
        Instant now = Instant.parse("2027-01-01T00:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
