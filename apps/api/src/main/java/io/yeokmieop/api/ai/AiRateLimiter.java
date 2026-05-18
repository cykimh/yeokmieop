package io.yeokmieop.api.ai;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.yeokmieop.api.common.exception.DomainException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 사용자별 AI 호출 한도. 분당/일별 두 카운터.
 * Caffeine TTL로 자동 리셋.
 *
 * - 일별 카운터: KST 자정 기준 정확한 리셋이 필요하면 별도 스케줄러로 교체.
 *   본 구현은 24h TTL이므로 마지막 호출로부터 24h. v1 트레이드오프.
 */
@Component
@Configuration
@EnableConfigurationProperties(AiRateLimitProperties.class)
public class AiRateLimiter {

    private final AiRateLimitProperties props;
    private final Clock clock;
    private final Cache<UUID, AtomicInteger> perMinuteCache;
    private final Cache<UUID, AtomicInteger> perDayCache;

    public AiRateLimiter(AiRateLimitProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
        this.perMinuteCache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(1))
                .maximumSize(10_000)
                .ticker(this::nanos)
                .build();
        this.perDayCache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofHours(24))
                .maximumSize(50_000)
                .ticker(this::nanos)
                .build();
    }

    /**
     * 호출 허용 시 카운트 증가, 한도 초과 시 429 던짐.
     */
    public void acquire(UUID userId) {
        AtomicInteger min = perMinuteCache.get(userId, k -> new AtomicInteger());
        AtomicInteger day = perDayCache.get(userId, k -> new AtomicInteger());

        if (min.get() >= props.perMinute()) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_MINUTE",
                    "AI 호출 분당 한도(%d회)를 초과했습니다. 잠시 후 다시 시도해 주세요.".formatted(props.perMinute()));
        }
        if (day.get() >= props.perDay()) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_DAY",
                    "AI 호출 일일 한도(%d회)를 초과했습니다.".formatted(props.perDay()));
        }
        min.incrementAndGet();
        day.incrementAndGet();
    }

    private long nanos() {
        return clock.instant().getEpochSecond() * 1_000_000_000L + clock.instant().getNano();
    }

    // 테스트용
    void resetAll() {
        perMinuteCache.invalidateAll();
        perDayCache.invalidateAll();
    }

    ZoneId zone() { return clock.getZone(); }
}
