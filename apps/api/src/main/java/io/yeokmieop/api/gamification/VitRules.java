package io.yeokmieop.api.gamification;

/**
 * VIT(지속력) 산정. 별도 함수로 분리.
 * 식: clamp(currentStreak * 2 + todaySolvedCount, 0, 100)
 */
public final class VitRules {

    private VitRules() {}

    public static int compute(int currentStreak, int todaySolvedCount) {
        int raw = currentStreak * 2 + todaySolvedCount;
        return Math.max(0, Math.min(100, raw));
    }
}
