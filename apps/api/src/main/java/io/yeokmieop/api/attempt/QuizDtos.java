package io.yeokmieop.api.attempt;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public final class QuizDtos {
    private QuizDtos() {}

    public record StartSessionRequest(
            @NotNull Long categoryId,
            @Min(1) int questionCount
    ) {}

    public record StartSessionResponse(UUID sessionId, Long categoryId, int questionCount) {}

    public record AttemptInput(
            @NotNull Long questionId,
            @Min(0) int selectedIdx,
            @Min(0) int timeSpentMs
    ) {}

    public record CompleteSessionRequest(
            @NotEmpty @Size(max = 50) List<@Valid AttemptInput> attempts
    ) {}

    public record SessionSummary(int correctCount, int expGained, boolean leveledUp, int newLevel) {}

    public record StatsDiff(int str, int intelligence, int vit) {}

    public record BadgeView(String code, String name) {}

    public record CompleteSessionResponse(
            SessionSummary session,
            StatsDiff statsDiff,
            List<BadgeView> newBadges
    ) {}

    /**
     * 결과 페이지의 풀이별 상세. 정답/사용자 선택 모두 노출(세션 종료 후이므로 안전).
     * explanationCached=true면 모달에서 추가 API 호출 없이 즉시 표시 가능.
     */
    public record AttemptDetail(
            Long questionId,
            String content,
            List<String> options,
            short answerIdx,
            short selectedIdx,
            boolean correct,
            short difficulty,
            boolean explanationCached,
            String explanation,
            Integer correctRatePercent
    ) {}
}
