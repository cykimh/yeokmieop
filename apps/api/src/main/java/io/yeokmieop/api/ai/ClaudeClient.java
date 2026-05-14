package io.yeokmieop.api.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Anthropic Messages API 직접 호출 (RestClient).
 *
 * SDK 의존성 없이 raw HTTP — 버전 호환 리스크 0.
 *
 * - 시스템 프롬프트는 cache_control: ephemeral 로 캐싱.
 * - 헤더로 anthropic-beta: prompt-caching-2024-07-31 (GA 이후에도 무해).
 * - fast = Haiku 기본, deep = Sonnet (어려운 해설용).
 */
@Component
@Configuration
@EnableConfigurationProperties(AnthropicProperties.class)
public class ClaudeClient {

    private static final Logger log = LoggerFactory.getLogger(ClaudeClient.class);
    private static final String BASE_URL = "https://api.anthropic.com";
    private static final String API_VERSION = "2023-06-01";
    private static final String BETA_HEADER = "prompt-caching-2024-07-31";

    private final RestClient http;
    private final AnthropicProperties props;
    private final boolean enabled;

    public ClaudeClient(AnthropicProperties props, RestClient.Builder builder) {
        this.props = props;
        this.enabled = props.apiKey() != null && !props.apiKey().isBlank();
        if (!enabled) {
            log.warn("ANTHROPIC_API_KEY not set — ClaudeClient calls will fail at runtime");
            this.http = null;
        } else {
            this.http = builder
                    .baseUrl(BASE_URL)
                    .defaultHeader("x-api-key", props.apiKey())
                    .defaultHeader("anthropic-version", API_VERSION)
                    .defaultHeader("anthropic-beta", BETA_HEADER)
                    .defaultHeader("content-type", "application/json")
                    .build();
        }
    }

    public String generate(String systemPrompt, String userPrompt, Tier tier) {
        if (!enabled) {
            throw new IllegalStateException("Claude API key not configured");
        }
        String model = switch (tier) {
            case FAST -> props.modelFast();
            case DEEP -> props.modelDeep();
        };

        var req = new MessageRequest(
                model,
                1024,
                List.of(new SystemBlock("text", systemPrompt, new CacheControl("ephemeral"))),
                List.of(new UserMessage("user", userPrompt))
        );

        MessageResponse resp = http.post()
                .uri("/v1/messages")
                .body(req)
                .retrieve()
                .body(MessageResponse.class);

        if (resp == null || resp.content() == null || resp.content().isEmpty()) {
            throw new IllegalStateException("Empty response from Claude API");
        }
        Map<String, Object> usage = resp.usage() == null ? Map.of() : resp.usage();
        log.info("Claude {} usage in={} out={} cache_read={}",
                model,
                usage.getOrDefault("input_tokens", 0),
                usage.getOrDefault("output_tokens", 0),
                usage.getOrDefault("cache_read_input_tokens", 0));

        StringBuilder sb = new StringBuilder();
        for (ContentBlock b : resp.content()) {
            if ("text".equals(b.type()) && b.text() != null) sb.append(b.text());
        }
        return sb.toString();
    }

    public enum Tier { FAST, DEEP }

    // ===== request/response DTOs =====

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record MessageRequest(
            String model,
            @JsonProperty("max_tokens") int maxTokens,
            List<SystemBlock> system,
            List<UserMessage> messages
    ) {}

    record SystemBlock(
            String type,
            String text,
            @JsonProperty("cache_control") CacheControl cacheControl
    ) {}

    record CacheControl(String type) {}

    record UserMessage(String role, String content) {}

    record MessageResponse(
            String id,
            String type,
            String role,
            List<ContentBlock> content,
            String model,
            Map<String, Object> usage
    ) {}

    record ContentBlock(String type, String text) {}
}
