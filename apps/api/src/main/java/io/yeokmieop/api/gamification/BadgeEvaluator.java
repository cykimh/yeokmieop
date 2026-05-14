package io.yeokmieop.api.gamification;

import io.yeokmieop.api.user.UserStat;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 세션 종료 시점에 어떤 뱃지 코드를 새로 부여할지 판정.
 * 이미 보유한 뱃지(`alreadyOwned`)는 제외한다.
 */
@Component
public class BadgeEvaluator {

    public List<String> evaluate(EvaluationContext ctx) {
        Set<String> owned = ctx.alreadyOwned();
        List<String> awarded = new ArrayList<>();

        if (ctx.isFirstSessionEver() && !owned.contains("FIRST_QUIZ")) {
            awarded.add("FIRST_QUIZ");
        }
        if (ctx.currentStreak() >= 7 && !owned.contains("STREAK_7")) {
            awarded.add("STREAK_7");
        }
        if (ctx.questionCount() == 10 && ctx.correctCount() == 10 && !owned.contains("PERFECT_10")) {
            awarded.add("PERFECT_10");
        }
        if (ctx.statsAfter().getStr() >= 70 && !owned.contains("STR_70")) {
            awarded.add("STR_70");
        }
        // NIGHT_OWL — 3회 누적이지만 본 컨텍스트에선 현재 세션이 자정~04:00에 시작되었는지만 표시,
        // 누적 카운트는 호출자에서 +1 후 ctx.nightSessionCount()로 전달.
        if (isNight(ctx.sessionStartLocal())
                && ctx.nightSessionCount() >= 3
                && !owned.contains("NIGHT_OWL")) {
            awarded.add("NIGHT_OWL");
        }
        return awarded;
    }

    private static boolean isNight(LocalTime t) {
        if (t == null) return false;
        return !t.isBefore(LocalTime.MIDNIGHT) && t.isBefore(LocalTime.of(4, 0));
    }

    public record EvaluationContext(
            boolean isFirstSessionEver,
            short currentStreak,
            int questionCount,
            int correctCount,
            UserStat statsAfter,
            LocalTime sessionStartLocal,
            int nightSessionCount,
            Set<String> alreadyOwned
    ) {}
}
