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
import static org.assertj.core.api.Assertions.assertThatNoException;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    @Autowired AuthService authService;
    @Autowired UserStatRepository userStats;
    @Autowired StreakRepository streaks;

    // ── 기존 테스트 (무회귀) ──────────────────────────────────────────────────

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

    // ── Phase 2 신규 테스트: 회전·폐기 ─────────────────────────────────────────

    /**
     * refresh 회전 검증:
     * 1) signup → 첫 refresh 토큰(r1)
     * 2) r1으로 refresh → 새 토큰쌍(r2). r1은 revoked.
     * 3) 옛 r1으로 다시 refresh → INVALID_REFRESH_TOKEN(401)
     * 4) 새 r2로 refresh → 정상
     */
    @Test
    void refresh_rotates_and_old_token_is_rejected() {
        int n = SEQ.incrementAndGet();
        var resp = authService.signup(new SignupRequest(
                "rotate%d@test.local".formatted(n),
                "password1234",
                "rotate-%d".formatted(n)
        ));
        String r1 = resp.tokens().refreshToken();

        // r1으로 refresh → 새 토큰쌍
        var pair2 = authService.refresh(r1);
        String r2 = pair2.refreshToken();
        assertThat(r2).isNotBlank().isNotEqualTo(r1);

        // 옛 r1 재사용 → 401
        assertThatThrownBy(() -> authService.refresh(r1))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("유효하지");

        // 새 r2는 정상
        var pair3 = authService.refresh(r2);
        assertThat(pair3.refreshToken()).isNotBlank();
    }

    /**
     * logout 폐기 검증:
     * 1) signup → refresh 토큰(r)
     * 2) logout(r) → 성공
     * 3) refresh(r) → INVALID_REFRESH_TOKEN(401)
     * 4) logout(r) 재호출 → 멱등, 예외 없음
     */
    @Test
    void logout_revokes_refresh_token() {
        int n = SEQ.incrementAndGet();
        var resp = authService.signup(new SignupRequest(
                "logout%d@test.local".formatted(n),
                "password1234",
                "logout-%d".formatted(n)
        ));
        String r = resp.tokens().refreshToken();

        // logout
        assertThatNoException().isThrownBy(() -> authService.logout(r));

        // 이후 refresh → 401
        assertThatThrownBy(() -> authService.refresh(r))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("유효하지");

        // 재호출 멱등
        assertThatNoException().isThrownBy(() -> authService.logout(r));
    }

    /**
     * 완전히 잘못된(서명 불량) refresh 토큰으로 logout → 예외 없음(멱등·사용자 열거 방지).
     */
    @Test
    void logout_with_invalid_token_is_silent() {
        assertThatNoException().isThrownBy(() -> authService.logout("this.is.not.a.valid.jwt"));
    }
}
