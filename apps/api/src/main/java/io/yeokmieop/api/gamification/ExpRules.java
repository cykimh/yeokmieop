package io.yeokmieop.api.gamification;

import java.util.List;

/**
 * 경험치 산정 규칙 (순수 함수).
 *
 * - 정답: +10
 * - 5연속 정답마다: +5 (combo 카운터는 오답에서 0으로 리셋)
 * - 신규 카테고리 첫 정답: +20 (v1은 한국사만이므로 호출자가 알아서 전달)
 */
public final class ExpRules {

    public static final int PER_CORRECT = 10;
    public static final int COMBO_BONUS = 5;
    public static final int COMBO_WINDOW = 5;
    public static final int NEW_CATEGORY_FIRST = 20;

    private ExpRules() {}

    public record Outcome(int total, int comboBonuses, boolean newCategoryAwarded) {}

    public static Outcome calculate(List<Boolean> correctness, boolean newCategoryFirstCorrect) {
        int total = 0;
        int comboCount = 0;
        int comboBonuses = 0;
        boolean awarded = false;

        for (boolean correct : correctness) {
            if (!correct) {
                comboCount = 0;
                continue;
            }
            total += PER_CORRECT;
            comboCount += 1;
            if (comboCount % COMBO_WINDOW == 0) {
                total += COMBO_BONUS;
                comboBonuses += 1;
            }
            if (newCategoryFirstCorrect && !awarded) {
                total += NEW_CATEGORY_FIRST;
                awarded = true;
            }
        }
        return new Outcome(total, comboBonuses, awarded);
    }
}
