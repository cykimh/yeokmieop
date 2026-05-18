package io.yeokmieop.api.ranking;

import io.yeokmieop.api.attempt.QuizDtos.AttemptInput;
import io.yeokmieop.api.attempt.QuizDtos.CompleteSessionRequest;
import io.yeokmieop.api.attempt.QuizDtos.StartSessionRequest;
import io.yeokmieop.api.attempt.QuizService;
import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.auth.AuthService;
import io.yeokmieop.api.question.Category;
import io.yeokmieop.api.question.CategoryRepository;
import io.yeokmieop.api.question.Question;
import io.yeokmieop.api.question.QuestionRepository;
import io.yeokmieop.api.ranking.RankingDtos.RankingPage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Limit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class RankingIntegrationTest {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final AtomicInteger SEQ = new AtomicInteger(0);

    @Autowired RankingService rankingService;
    @Autowired AuthService authService;
    @Autowired QuizService quizService;
    @Autowired CategoryRepository categories;
    @Autowired QuestionRepository questions;
    @Autowired JdbcTemplate jdbc;

    @Test
    void monthly_season_filters_participants_and_orders_by_level_exp() {
        Category cat = findCat();
        UUID a = play(cat);
        UUID b = play(cat);
        UUID c = play(cat);

        jdbc.update("UPDATE users SET level = 5, exp = 100 WHERE id = ?", a);
        jdbc.update("UPDATE users SET level = 3, exp = 50  WHERE id = ?", b);
        jdbc.update("UPDATE users SET level = 1, exp = 0   WHERE id = ?", c);

        // 다른 통합 테스트가 같은 컨테이너 DB에 현재-시각 attempt를 남기므로,
        // 충돌 없는 먼 과거 시즌으로 격리한다.
        YearMonth seasonAB = YearMonth.of(2001, 6);
        YearMonth seasonC = YearMonth.of(2001, 5);
        backdate(a, seasonAB.atDay(15));
        backdate(b, seasonAB.atDay(15));
        backdate(c, seasonC.atDay(15));

        // 2001-06: a(1위, level5), b(2위, level3), c 제외
        RankingPage page = rankingService.page(a, seasonAB.toString(), 0);
        assertThat(page.season()).isEqualTo("2001-06");
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.entries()).hasSize(2);
        assertThat(page.entries().get(0).rank()).isEqualTo(1);
        assertThat(page.entries().get(0).isMe()).isTrue();
        assertThat(page.entries().get(0).level()).isEqualTo(5);
        assertThat(page.entries().get(1).rank()).isEqualTo(2);
        assertThat(page.entries().get(1).level()).isEqualTo(3);
        assertThat(page.me()).isNotNull();
        assertThat(page.me().rank()).isEqualTo(1);

        // 2001-05: c 만, a 는 미활동이라 me=null
        RankingPage prev = rankingService.page(a, seasonC.toString(), 0);
        assertThat(prev.total()).isEqualTo(1);
        assertThat(prev.entries()).hasSize(1);
        assertThat(prev.me()).isNull();
    }

    @Test
    void invalid_season_format_rejected() {
        Category cat = findCat();
        UUID u = play(cat);
        org.assertj.core.api.Assertions
                .assertThatThrownBy(() -> rankingService.page(u, "2026/05", 0))
                .hasMessageContaining("yyyy-MM");
    }

    private UUID play(Category cat) {
        int n = SEQ.incrementAndGet();
        UUID userId = authService.signup(new SignupRequest(
                "rank%d@test.local".formatted(n), "password1234", "랭커%d".formatted(n)
        )).user().id();
        Question q = questions.sample(cat.getId(), null, Limit.of(1)).get(0);
        var start = quizService.start(userId, new StartSessionRequest(cat.getId(), 1));
        quizService.complete(userId, start.sessionId(),
                new CompleteSessionRequest(List.of(new AttemptInput(q.getId(), q.getAnswerIdx(), 4_000))));
        return userId;
    }

    private void backdate(UUID userId, LocalDate day) {
        Timestamp ts = Timestamp.from(day.atStartOfDay(KST).toInstant());
        jdbc.update("UPDATE attempt_logs SET attempted_at = ? WHERE user_id = ?", ts, userId);
    }

    private Category findCat() {
        return categories.findAll().stream()
                .filter(c -> "KR_JOSEON_LATE".equals(c.getCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("KR_JOSEON_LATE missing"));
    }
}
