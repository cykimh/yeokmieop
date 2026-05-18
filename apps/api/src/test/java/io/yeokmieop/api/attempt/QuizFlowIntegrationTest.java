package io.yeokmieop.api.attempt;

import io.yeokmieop.api.attempt.QuizDtos.AttemptInput;
import io.yeokmieop.api.attempt.QuizDtos.CompleteSessionRequest;
import io.yeokmieop.api.attempt.QuizDtos.StartSessionRequest;
import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.auth.AuthService;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.question.Category;
import io.yeokmieop.api.question.CategoryRepository;
import io.yeokmieop.api.question.Question;
import io.yeokmieop.api.question.QuestionRepository;
import io.yeokmieop.api.user.UserStat;
import io.yeokmieop.api.user.UserStatRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Limit;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class QuizFlowIntegrationTest {

    private static final AtomicInteger EMAIL_SEQ = new AtomicInteger(0);

    @Autowired QuizService quizService;
    @Autowired AuthService authService;
    @Autowired CategoryRepository categories;
    @Autowired QuestionRepository questions;
    @Autowired UserStatRepository userStats;

    @Test
    void perfect_10_session_updates_exp_level_stats_badges() {
        UUID userId = signupNew();
        Category cat = findCategoryByCode("KR_JOSEON_LATE");
        List<Question> qs = questions.sample(cat.getId(), null, Limit.of(10));
        assertThat(qs).hasSize(10);

        var start = quizService.start(userId, new StartSessionRequest(cat.getId(), 10));

        var attempts = qs.stream()
                .map(q -> new AttemptInput(q.getId(), q.getAnswerIdx(), 5_000))
                .toList();
        var result = quizService.complete(userId, start.sessionId(), new CompleteSessionRequest(attempts));

        // 정답수
        assertThat(result.session().correctCount()).isEqualTo(10);
        // EXP: 단계형 콤보 10연속 = 10+10+15+15+20+20+20+20+20+30 = 180
        assertThat(result.session().expGained()).isEqualTo(180);
        // 180 >= threshold(1)=100 → 레벨업
        assertThat(result.session().leveledUp()).isTrue();
        assertThat(result.session().newLevel()).isEqualTo(2);

        // 스탯 변화 (정확한 값보다 부호로 검증해 알고리즘 미세 변경에 견고)
        assertThat(result.statsDiff().str()).isPositive();
        assertThat(result.statsDiff().intelligence()).isEqualTo(2);   // 평균 5s ≤ 15s
        assertThat(result.statsDiff().vit()).isPositive();             // streak 1일 + 10문항

        // 뱃지: 첫 세션 + 10/10 만점
        assertThat(result.newBadges()).extracting(QuizDtos.BadgeView::code)
                .contains("FIRST_QUIZ", "PERFECT_10");

        // 실제 DB에 stat이 반영되었는지
        UserStat persisted = userStats.findById(userId).orElseThrow();
        assertThat(persisted.getStr()).isGreaterThan((short) 10);
        assertThat(persisted.getIntelligence()).isEqualTo((short) 12);
    }

    @Test
    void cannot_complete_same_session_twice() {
        UUID userId = signupNew();
        Category cat = findCategoryByCode("KR_JOSEON_LATE");
        List<Question> qs = questions.sample(cat.getId(), null, Limit.of(3));
        var start = quizService.start(userId, new StartSessionRequest(cat.getId(), 3));
        var attempts = qs.stream()
                .map(q -> new AttemptInput(q.getId(), q.getAnswerIdx(), 4_000))
                .toList();

        quizService.complete(userId, start.sessionId(), new CompleteSessionRequest(attempts));

        assertThatThrownBy(() ->
                quizService.complete(userId, start.sessionId(), new CompleteSessionRequest(attempts))
        )
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("이미 완료");
    }

    @Test
    void cannot_complete_another_users_session() {
        UUID ownerId = signupNew();
        UUID intruderId = signupNew();
        Category cat = findCategoryByCode("KR_JOSEON_LATE");
        List<Question> qs = questions.sample(cat.getId(), null, Limit.of(3));
        var start = quizService.start(ownerId, new StartSessionRequest(cat.getId(), 3));
        var attempts = qs.stream()
                .map(q -> new AttemptInput(q.getId(), q.getAnswerIdx(), 4_000))
                .toList();

        assertThatThrownBy(() ->
                quizService.complete(intruderId, start.sessionId(), new CompleteSessionRequest(attempts))
        )
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("다른 사용자");
    }

    @Test
    void session_detail_returns_user_attempts_with_correct_flags() {
        UUID userId = signupNew();
        Category cat = findCategoryByCode("KR_JOSEON_LATE");
        List<Question> qs = questions.sample(cat.getId(), null, Limit.of(5));
        var start = quizService.start(userId, new StartSessionRequest(cat.getId(), 5));

        // 첫 문항 정답, 나머지 오답
        var input = new java.util.ArrayList<AttemptInput>();
        for (int i = 0; i < qs.size(); i++) {
            Question q = qs.get(i);
            int selected = (i == 0) ? q.getAnswerIdx() : (q.getAnswerIdx() + 1) % 4;
            input.add(new AttemptInput(q.getId(), selected, 5_000));
        }
        quizService.complete(userId, start.sessionId(), new CompleteSessionRequest(input));

        var details = quizService.getSessionDetail(userId, start.sessionId());
        assertThat(details).hasSize(5);
        assertThat(details.get(0).correct()).isTrue();
        for (int i = 1; i < details.size(); i++) {
            assertThat(details.get(i).correct()).isFalse();
        }
        // V2 시드 문항에는 explanation이 미리 들어있음
        assertThat(details).allSatisfy(d -> assertThat(d.explanationCached()).isTrue());
    }

    @Test
    void session_detail_blocks_other_users() {
        UUID owner = signupNew();
        UUID intruder = signupNew();
        Category cat = findCategoryByCode("KR_JOSEON_LATE");
        var start = quizService.start(owner, new StartSessionRequest(cat.getId(), 3));

        assertThatThrownBy(() -> quizService.getSessionDetail(intruder, start.sessionId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("다른 사용자");
    }

    @Test
    void wrong_answers_yield_zero_exp_but_record_attempts() {
        UUID userId = signupNew();
        Category cat = findCategoryByCode("KR_JOSEON_LATE");
        List<Question> qs = questions.sample(cat.getId(), null, Limit.of(5));
        var start = quizService.start(userId, new StartSessionRequest(cat.getId(), 5));

        // 항상 (정답 + 1) % 4 → 무조건 오답
        var attempts = qs.stream()
                .map(q -> new AttemptInput(q.getId(), (q.getAnswerIdx() + 1) % 4, 6_000))
                .toList();

        var result = quizService.complete(userId, start.sessionId(), new CompleteSessionRequest(attempts));
        assertThat(result.session().correctCount()).isZero();
        assertThat(result.session().expGained()).isZero();
        assertThat(result.session().leveledUp()).isFalse();
    }

    @Test
    void session_detail_exposes_per_question_correct_rate() {
        Category cat = findCategoryByCode("KR_JOSEON_LATE");
        Question q = questions.sample(cat.getId(), null, Limit.of(1)).get(0);

        // 유저 A: 정답
        UUID a = signupNew();
        var startA = quizService.start(a, new StartSessionRequest(cat.getId(), 1));
        quizService.complete(a, startA.sessionId(),
                new CompleteSessionRequest(List.of(new AttemptInput(q.getId(), q.getAnswerIdx(), 5_000))));

        // 유저 B: 오답
        UUID b = signupNew();
        var startB = quizService.start(b, new StartSessionRequest(cat.getId(), 1));
        quizService.complete(b, startB.sessionId(),
                new CompleteSessionRequest(List.of(
                        new AttemptInput(q.getId(), (q.getAnswerIdx() + 1) % 4, 5_000))));

        // 1정답 / 1오답 → 50%
        var detailB = quizService.getSessionDetail(b, startB.sessionId());
        assertThat(detailB).hasSize(1);
        assertThat(detailB.get(0).correctRatePercent()).isEqualTo(50);
    }

    private UUID signupNew() {
        int n = EMAIL_SEQ.incrementAndGet();
        var resp = authService.signup(new SignupRequest(
                "user%d@test.local".formatted(n),
                "password1234",
                "테스터%d".formatted(n)
        ));
        return resp.user().id();
    }

    private Category findCategoryByCode(String code) {
        return categories.findAll().stream()
                .filter(c -> code.equals(c.getCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(code + " category missing — V1 seed not applied?"));
    }
}
