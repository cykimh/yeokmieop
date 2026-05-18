package io.yeokmieop.api.ai;

import io.yeokmieop.api.common.exception.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiRateLimiterTest {

    @Test
    void allows_calls_within_per_minute_limit() {
        var limiter = new AiRateLimiter(new AiRateLimitProperties(3, 100), Clock.systemDefaultZone());
        UUID user = UUID.randomUUID();
        for (int i = 0; i < 3; i++) limiter.acquire(user);
        assertThat(true).isTrue(); // 통과해야 함
    }

    @Test
    void blocks_calls_exceeding_per_minute_limit() {
        var limiter = new AiRateLimiter(new AiRateLimitProperties(2, 100), Clock.systemDefaultZone());
        UUID user = UUID.randomUUID();
        limiter.acquire(user);
        limiter.acquire(user);
        assertThatThrownBy(() -> limiter.acquire(user))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("분당");
    }

    @Test
    void blocks_calls_exceeding_per_day_limit_even_within_minute() {
        var limiter = new AiRateLimiter(new AiRateLimitProperties(100, 2), Clock.systemDefaultZone());
        UUID user = UUID.randomUUID();
        limiter.acquire(user);
        limiter.acquire(user);
        assertThatThrownBy(() -> limiter.acquire(user))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("일일");
    }

    @Test
    void per_user_counters_are_independent() {
        var limiter = new AiRateLimiter(new AiRateLimitProperties(1, 100), Clock.systemDefaultZone());
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        limiter.acquire(a);
        // 다른 사용자는 영향 없음
        limiter.acquire(b);
        assertThatThrownBy(() -> limiter.acquire(a))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void default_values_kick_in_for_non_positive_props() {
        var props = new AiRateLimitProperties(0, -1);
        assertThat(props.perMinute()).isEqualTo(5);
        assertThat(props.perDay()).isEqualTo(50);
    }
}
