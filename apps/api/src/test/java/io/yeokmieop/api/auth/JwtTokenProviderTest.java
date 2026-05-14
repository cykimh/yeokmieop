package io.yeokmieop.api.auth;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private final JwtTokenProvider provider = new JwtTokenProvider(
            new JwtProperties("test-secret-must-be-at-least-32-characters", 30, 14)
    );

    @Test
    void access_token_round_trip() {
        UUID id = UUID.randomUUID();
        String token = provider.issueAccess(id);
        assertThat(provider.parseAccess(token)).isEqualTo(id);
    }

    @Test
    void refresh_token_round_trip() {
        UUID id = UUID.randomUUID();
        String token = provider.issueRefresh(id);
        assertThat(provider.parseRefresh(token)).isEqualTo(id);
    }

    @Test
    void access_token_is_not_accepted_as_refresh() {
        String access = provider.issueAccess(UUID.randomUUID());
        assertThatThrownBy(() -> provider.parseRefresh(access))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refresh_token_is_not_accepted_as_access() {
        String refresh = provider.issueRefresh(UUID.randomUUID());
        assertThatThrownBy(() -> provider.parseAccess(refresh))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void secret_must_be_at_least_32_chars() {
        assertThatThrownBy(() -> new JwtTokenProvider(new JwtProperties("short", 30, 14)))
                .isInstanceOf(IllegalStateException.class);
    }
}
