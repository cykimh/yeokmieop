package io.yeokmieop.api.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai.rate-limit")
public record AiRateLimitProperties(int perMinute, int perDay) {
    public AiRateLimitProperties {
        if (perMinute <= 0) perMinute = 5;
        if (perDay <= 0) perDay = 50;
    }
}
