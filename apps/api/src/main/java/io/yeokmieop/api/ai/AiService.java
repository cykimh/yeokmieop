package io.yeokmieop.api.ai;

import io.yeokmieop.api.ai.AiDtos.CoachingResponse;
import io.yeokmieop.api.ai.AiDtos.ExplainRequest;
import io.yeokmieop.api.ai.AiDtos.ExplainResponse;
import io.yeokmieop.api.ai.ClaudeClient.Tier;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.question.Question;
import io.yeokmieop.api.question.QuestionRepository;
import io.yeokmieop.api.user.User;
import io.yeokmieop.api.user.UserRepository;
import io.yeokmieop.api.user.UserStat;
import io.yeokmieop.api.user.UserStatRepository;
import io.yeokmieop.api.user.Streak;
import io.yeokmieop.api.user.StreakRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.IntStream;

@Service
public class AiService {

    private static final String EXPLAIN_SYSTEM = """
            당신은 한국사 자격증 시험 학습 코치입니다.
            학생이 풀이한 객관식 문제에 대한 해설을 작성합니다.

            규칙:
            - 정답인 보기가 왜 옳은지 핵심 근거를 제시한다.
            - 학생이 선택한 오답 보기가 왜 틀렸는지 구체적으로 짚는다 (정답을 맞췄다면 생략).
            - 시대·인물·사건의 연결을 명확히 한다.
            - 길이는 4~7문장. 중복·군더더기 없이.
            - 평어체("…이다", "…이었다") 사용.
            """;

    private static final String COACHING_SYSTEM = """
            당신은 한국사 학습 코치입니다.
            학습자의 현재 상태를 보고 오늘 한 줄 응원 메시지를 작성합니다.

            규칙:
            - 한 문장, 60자 이내, 따뜻하지만 담백하게.
            - 데이터가 약점을 시사하면 격려 + 구체적 행동 1개.
            - 이모지 금지. 평어체로.
            """;

    private final QuestionRepository questions;
    private final UserRepository users;
    private final UserStatRepository stats;
    private final StreakRepository streaks;
    private final ClaudeClient claude;

    public AiService(QuestionRepository questions, UserRepository users,
                     UserStatRepository stats, StreakRepository streaks, ClaudeClient claude) {
        this.questions = questions;
        this.users = users;
        this.stats = stats;
        this.streaks = streaks;
        this.claude = claude;
    }

    @Transactional
    public ExplainResponse explain(ExplainRequest req) {
        Question q = questions.findById(req.questionId())
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "QUESTION_NOT_FOUND", "문항을 찾을 수 없습니다."));

        if (q.getExplanation() != null && !q.getExplanation().isBlank()) {
            return new ExplainResponse(q.getExplanation(), true);
        }

        // 난이도가 높으면 deep, 아니면 fast
        Tier tier = q.getDifficulty() >= 4 ? Tier.DEEP : Tier.FAST;
        String userPrompt = buildExplainPrompt(q, req.selectedIdx());
        String generated = claude.generate(EXPLAIN_SYSTEM, userPrompt, tier);

        q.updateExplanation(generated);
        return new ExplainResponse(generated, false);
    }

    @Transactional(readOnly = true)
    public CoachingResponse coachFor(UUID userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "사용자가 없습니다."));
        UserStat stat = stats.findById(userId).orElse(null);
        Streak streak = streaks.findById(userId).orElse(null);

        String prompt = """
                닉네임: %s
                레벨: %d, 경험치: %d
                STR=%d, INT=%d, VIT=%d
                현재 streak: %d일

                위 사용자에게 줄 오늘의 한 줄 코칭을 작성해 주세요.
                """.formatted(
                user.getNickname(), user.getLevel(), user.getExp(),
                stat != null ? stat.getStr() : 10,
                stat != null ? stat.getIntelligence() : 10,
                stat != null ? stat.getVit() : 10,
                streak != null ? streak.getCurrentStreak() : 0
        );

        return new CoachingResponse(claude.generate(COACHING_SYSTEM, prompt, Tier.FAST));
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
