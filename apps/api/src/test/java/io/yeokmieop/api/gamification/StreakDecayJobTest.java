package io.yeokmieop.api.gamification;

import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.auth.AuthService;
import io.yeokmieop.api.user.Streak;
import io.yeokmieop.api.user.StreakRepository;
import io.yeokmieop.api.user.UserStat;
import io.yeokmieop.api.user.UserStatRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class StreakDecayJobTest {

    private static final AtomicInteger SEQ = new AtomicInteger(0);

    @Autowired StreakDecayJob job;
    @Autowired AuthService authService;
    @Autowired StreakRepository streaks;
    @Autowired UserStatRepository userStats;

    @Test
    void user_active_today_is_not_affected() {
        UUID userId = signupAndPrepare(LocalDate.of(2026, 5, 14), 50, 5);
        int affected = job.decay(LocalDate.of(2026, 5, 14));
        assertThat(affected).isZero();
        assertThat(streaks.findById(userId).orElseThrow().getCurrentStreak()).isEqualTo((short) 5);
        assertThat(userStats.findById(userId).orElseThrow().getVit()).isEqualTo((short) 50);
    }

    @Test
    void absent_one_day_decreases_vit_by_10_keeps_streak() {
        UUID userId = signupAndPrepare(LocalDate.of(2026, 5, 13), 50, 7);
        int affected = job.decay(LocalDate.of(2026, 5, 14));
        assertThat(affected).isEqualTo(1);
        Streak s = streaks.findById(userId).orElseThrow();
        UserStat st = userStats.findById(userId).orElseThrow();
        assertThat(s.getCurrentStreak()).isEqualTo((short) 7);    // 유지
        assertThat(st.getVit()).isEqualTo((short) 40);             // -10
    }

    @Test
    void absent_two_days_resets_streak_and_zeros_vit() {
        UUID userId = signupAndPrepare(LocalDate.of(2026, 5, 12), 50, 7);
        int affected = job.decay(LocalDate.of(2026, 5, 14));
        assertThat(affected).isEqualTo(1);
        Streak s = streaks.findById(userId).orElseThrow();
        UserStat st = userStats.findById(userId).orElseThrow();
        assertThat(s.getCurrentStreak()).isZero();
        assertThat(st.getVit()).isZero();
    }

    @Test
    void absent_three_days_same_as_two_days() {
        UUID userId = signupAndPrepare(LocalDate.of(2026, 5, 11), 30, 3);
        int affected = job.decay(LocalDate.of(2026, 5, 14));
        assertThat(affected).isEqualTo(1);
        assertThat(streaks.findById(userId).orElseThrow().getCurrentStreak()).isZero();
        assertThat(userStats.findById(userId).orElseThrow().getVit()).isZero();
    }

    /** 회원 가입 후 streak/stat을 테스트가 원하는 값으로 직접 세팅. */
    private UUID signupAndPrepare(LocalDate lastActive, int vit, int currentStreak) {
        int n = SEQ.incrementAndGet();
        var resp = authService.signup(new SignupRequest(
                "decay%d@test.local".formatted(n),
                "password1234",
                "decay-%d".formatted(n)
        ));
        UUID userId = resp.user().id();

        // streak 직접 조작
        Streak s = streaks.findById(userId).orElseThrow();
        // markActive를 lastActive 시점 모드로 호출
        s.markActive(lastActive);
        // currentStreak 값을 지정값으로 맞추기 위해 markActive를 (current-1)일 만큼 더 호출
        for (int i = 1; i < currentStreak; i++) {
            // 일자별 다음 날로 진행하며 호출
            // 마지막 활동일을 lastActive로 끝나도록 역방향이 아니라 정방향으로:
        }
        // 단순화를 위해 직접 필드 조작 대신 reset 후 빌드
        s.markActive(lastActive.minusDays(currentStreak - 1L));
        for (int i = 1; i < currentStreak; i++) {
            s.markActive(lastActive.minusDays(currentStreak - 1L - i));
        }
        streaks.save(s);

        UserStat st = userStats.findById(userId).orElseThrow();
        st.apply(st.getStr(), st.getIntelligence(), vit);
        userStats.save(st);
        return userId;
    }
}
