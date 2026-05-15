package io.yeokmieop.api.ai;

import io.yeokmieop.api.ai.AiDtos.CoachingResponse;
import io.yeokmieop.api.ai.AiDtos.ExplainRequest;
import io.yeokmieop.api.ai.AiDtos.ExplainResponse;
import io.yeokmieop.api.ai.ClaudeClient.Tier;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.gamification.Rank;
import io.yeokmieop.api.question.Question;
import io.yeokmieop.api.question.QuestionRepository;
import io.yeokmieop.api.user.User;
import io.yeokmieop.api.user.UserRepository;
import io.yeokmieop.api.user.UserStat;
import io.yeokmieop.api.user.UserStatRepository;
import io.yeokmieop.api.user.Streak;
import io.yeokmieop.api.user.StreakRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

@Service
public class AiService {

    private static final String EXPLAIN_SYSTEM = """
            당신은 역사 학습 코치입니다.
            학생이 풀이한 객관식 문제에 대한 해설을 작성합니다.

            규칙:
            - 정답인 보기가 왜 옳은지 핵심 근거를 제시한다.
            - 학생이 선택한 오답 보기가 왜 틀렸는지 구체적으로 짚는다 (정답을 맞췄다면 생략).
            - 시대·인물·사건의 연결을 명확히 한다.
            - 길이는 4~7문장. 중복·군더더기 없이.
            - 평어체("…이다", "…이었다") 사용.
            """;

    private static final String COACHING_SYSTEM = """
            당신은 역사 RPG 게임의 학습 코치입니다.
            학습자는 퀴즈를 풀어 EXP를 모으고 관직 등급(백성·향리·현감·군수·관찰사·판서·영의정)을 올립니다.
            현재 상태를 보고 오늘 한 줄 응원 메시지를 작성합니다.

            규칙:
            - 한 문장, 60자 이내, 따뜻하지만 담백하게.
            - 데이터가 약점을 시사하면 격려 + 구체적 행동 1개.
            - 현재 관직을 직접 호명("○○님") 하지 말고, 관직의 격에 어울리는 어조로 자연스럽게 녹인다.
            - 이모지 금지. 평어체로.
            """;

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private static final List<String> COACHING_FALLBACKS = List.of(
            "오늘도 한 문제부터 시작해 보세요.",
            "어제의 자신보다 한 발자국 더.",
            "꾸준함이 가장 빠른 길입니다.",
            "지금 한 문제가 내일의 점수를 만듭니다."
    );

    private final QuestionRepository questions;
    private final UserRepository users;
    private final UserStatRepository stats;
    private final StreakRepository streaks;
    private final ClaudeClient claude;
    private final AiRateLimiter rateLimiter;

    public AiService(QuestionRepository questions, UserRepository users,
                     UserStatRepository stats, StreakRepository streaks,
                     ClaudeClient claude, AiRateLimiter rateLimiter) {
        this.questions = questions;
        this.users = users;
        this.stats = stats;
        this.streaks = streaks;
        this.claude = claude;
        this.rateLimiter = rateLimiter;
    }

    @Transactional
    public ExplainResponse explain(UUID userId, ExplainRequest req) {
        Question q = questions.findById(req.questionId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "QUESTION_NOT_FOUND", "문항을 찾을 수 없습니다."));

        if (q.getExplanation() != null && !q.getExplanation().isBlank()) {
            return new ExplainResponse(q.getExplanation(), true);
        }

        // 캐시 미스인 경우만 rate limit 차감 (실제 외부 호출이 일어나므로)
        rateLimiter.acquire(userId);

        // 난이도가 높으면 deep, 아니면 fast
        Tier tier = q.getDifficulty() >= 4 ? Tier.DEEP : Tier.FAST;
        String userPrompt = buildExplainPrompt(q, req.selectedIdx());

        try {
            String generated = claude.generate(EXPLAIN_SYSTEM, userPrompt, tier);
            q.updateExplanation(generated);
            return new ExplainResponse(generated, false);
        } catch (RestClientException | IllegalStateException e) {
            log.warn("Claude explain failed (qid={}): {}", q.getId(), e.toString());
            String fb = "AI 해설을 일시적으로 사용할 수 없습니다. 정답은 %d번입니다.".formatted(q.getAnswerIdx() + 1);
            return new ExplainResponse(fb, false);
        }
    }

    @Transactional(readOnly = true)
    public CoachingResponse coachFor(UUID userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "사용자가 없습니다."));
        UserStat stat = stats.findById(userId).orElse(null);
        Streak streak = streaks.findById(userId).orElse(null);

        // 코칭은 한도 초과 시 fallback (사용자에게 429 노출하지 않음)
        try {
            rateLimiter.acquire(userId);
        } catch (DomainException e) {
            return new CoachingResponse(randomFallback());
        }

        String prompt = buildCoachingPrompt(user, stat, streak);

        try {
            return new CoachingResponse(claude.generate(COACHING_SYSTEM, prompt, Tier.FAST));
        } catch (RestClientException | IllegalStateException e) {
            log.warn("Claude coaching failed: {}", e.toString());
            return new CoachingResponse(randomFallback());
        }
    }

    private String randomFallback() {
        return COACHING_FALLBACKS.get(ThreadLocalRandom.current().nextInt(COACHING_FALLBACKS.size()));
    }

    static String buildCoachingPrompt(User user, UserStat stat, Streak streak) {
        Rank rank = Rank.forLevel(user.getLevel());
        Integer nextAt = rank.nextRankAtLevel();
        String rankProgress = (nextAt == null)
                ? "최고 관직 도달"
                : "다음 관직(%s)까지 %d레벨".formatted(rank.next().displayName(), nextAt - user.getLevel());

        return """
                닉네임: %s
                현재 관직: %s (Lv %d)
                %s
                경험치: %d
                STR=%d, INT=%d, VIT=%d
                현재 streak: %d일

                위 사용자에게 줄 오늘의 한 줄 코칭을 작성해 주세요.
                """.formatted(
                user.getNickname(),
                rank.displayName(), user.getLevel(),
                rankProgress,
                user.getExp(),
                stat != null ? stat.getStr() : 10,
                stat != null ? stat.getIntelligence() : 10,
                stat != null ? stat.getVit() : 10,
                streak != null ? streak.getCurrentStreak() : 0
        );
    }

    private String buildExplainPrompt(Question q, int selectedIdx) {
        String numbered = IntStream.range(0, q.getOptions().size())
                .mapToObj(i -> "%d) %s".formatted(i + 1, q.getOptions().get(i)))
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");
        boolean correct = q.isCorrect(selectedIdx);
        return """
                [문제]
                %s

                [보기]
                %s

                [정답] %d번
                [학생이 선택한 답] %d번 (%s)

                위 문제의 해설을 작성해 주세요.
                """.formatted(
                q.getContent(),
                numbered,
                q.getAnswerIdx() + 1,
                selectedIdx + 1,
                correct ? "정답" : "오답"
        );
    }
}
