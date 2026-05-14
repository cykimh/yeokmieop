package io.yeokmieop.api.gamification;

import io.yeokmieop.api.user.UserStat;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 스탯 계산 — 세션 결과로부터 STR/INT/VIT 변화량을 산정한다.
 *
 * v0 구현 (PRD §5.1 참조):
 * - STR: 카테고리별 가중 정답률을 100점 척도로. 본 v0에선 세션 단위로 단순화하여
 *        이번 세션의 (Σ correct*difficulty) / (Σ difficulty) * 100을 본인 기존값과 EMA(α=0.3)로 갱신.
 * - INT: 30문항 미만 시 50 고정. 30문항 누적 시 추후 percentile 기반으로 교체. 본 v0에선 평균 풀이시간이
 *        15초 이하면 +2, 30초 이상이면 -2.
 * - VIT: streak·일일 학습량은 별도 갱신. 본 메서드는 변화 없음(0).
 */
@Component
public class StatCalculator {

    public record AttemptSample(boolean correct, int difficulty, int timeSpentMs) {}

    public StatDelta forSession(UserStat current, List<AttemptSample> samples) {
        if (samples.isEmpty()) return StatDelta.ZERO;

        int strDelta = computeStrDelta(current.getStr(), samples);
        int intDelta = computeIntDelta(samples);
        return new StatDelta(strDelta, intDelta, 0);
    }

    private int computeStrDelta(short currentStr, List<AttemptSample> samples) {
        double weightedCorrect = 0;
        double weightSum = 0;
        for (var s : samples) {
            weightSum += s.difficulty();
            if (s.correct()) weightedCorrect += s.difficulty();
        }
        if (weightSum == 0) return 0;
        double sessionScore = (weightedCorrect / weightSum) * 100.0;
        double updated = currentStr * 0.7 + sessionScore * 0.3;
        return (int) Math.round(updated - currentStr);
    }

    private int computeIntDelta(List<AttemptSample> samples) {
        long avgMs = samples.stream().mapToInt(AttemptSample::timeSpentMs).sum() / samples.size();
        if (avgMs <= 15_000L) return +2;
        if (avgMs >= 30_000L) return -2;
        return 0;
    }
}
