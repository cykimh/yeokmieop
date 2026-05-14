package io.yeokmieop.api.auth;

import io.yeokmieop.api.auth.AuthDtos.LoginRequest;
import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.user.StreakRepository;
import io.yeokmieop.api.user.UserStatRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    @Autowired AuthService authService;
    @Autowired UserStatRepository userStats;
    @Autowired StreakRepository streaks;

    @Test
    void signup_creates_user_stat_and_streak() {
        int n = SEQ.incrementAndGet();
        var resp = authService.signup(new SignupRequest(
                "auth%d@test.local".formatted(n),
                "password1234",
                "auth-tester-%d".formatted(n)
        ));
        UUID id = resp.user().id();

        assertThat(resp.user().level()).isEqualTo(1);
        assertThat(resp.user().exp()).isZero();
        assertThat(resp.tokens().accessToken()).isNotBlank();
        assertThat(resp.tokens().refreshToken()).isNotBlank();

        // 1:1 보조 엔티티 자동 생성
        assertThat(userStats.findById(id)).isPresent();
        assertThat(streaks.findById(id)).isPresent();
    }

    @Test
    void signup_with_duplicate_email_fails() {
        int n = SEQ.incrementAndGet();
        var req = new SignupRequest(
                "dup%d@test.local".formatted(n),
                "password1234",
                "dup-%d-a".formatted(n)
        );
        authService.signup(req);

        var req2 = new SignupRequest(req.email(), "password1234", "dup-%d-b".formatted(n));
        assertThatThrownBy(() -> authService.signup(req2))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("이메일");
    }

    @Test
    void login_returns_tokens_for_correct_password() {
        int n = SEQ.incrementAndGet();
        String email = "login%d@test.local".formatted(n);
        authService.signup(new SignupRequest(email, "password1234", "loginer-%d".formatted(n)));

        var resp = authService.login(new LoginRequest(email, "password1234"));
        assertThat(resp.tokens().accessToken()).isNotBlank();
    }

    @Test
    void login_with_wrong_password_returns_401() {
        int n = SEQ.incrementAndGet();
        String email = "wrong%d@test.local".formatted(n);
        authService.signup(new SignupRequest(email, "password1234", "wrong-%d".formatted(n)));

        assertThatThrownBy(() -> authService.login(new LoginRequest(email, "WRONGpassword")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("올바르지");
    }
}
