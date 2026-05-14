package io.yeokmieop.api.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.anthropic")
public record AnthropicProperties(
        String apiKey,
        String modelFast,
        String modelDeep
) {}
