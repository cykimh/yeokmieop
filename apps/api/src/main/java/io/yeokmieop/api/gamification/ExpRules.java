package io.yeokmieop.api.gamification;

import java.util.List;

/**
 * 경험치 산정 규칙 (순수 함수).
 *
 * - 정답 1문항 기본: +10 (PER_CORRECT)
 * - 단계형 콤보 배수 (연속 정답 카운터, 오답 시 0 리셋):
 *   콤보 ≥3 → ×1.5, ≥5 → ×2.0, ≥10 → ×3.0 (정수 floor)
 * - 신규 카테고리 첫 정답: +20 (v1은 한국사만이므로 호출자가 알아서 전달)
 *
 * 예) 5연속: 10+10+15+15+20 = 70 / 10연속: 10·2+15·2+20·5+30 = 180
 */
public final class ExpRules {

    public static final int PER_CORRECT = 10;
    public static final int COMBO_T1 = 3;   // ×1.5
    public static final int COMBO_T2 = 5;   // ×2.0
    public static final int COMBO_T3 = 10;  // ×3.0
    public static final int NEW_CATEGORY_FIRST = 20;

    private ExpRules() {}

    /** {@code comboBonuses} = 배수(>1.0)가 적용된 문항 수. */
    public record Outcome(int total, int comboBonuses, boolean newCategoryAwarded) {}

    static double multiplier(int comboCount) {
        if (comboCount >= COMBO_T3) return 3.0;
        if (comboCount >= COMBO_T2) return 2.0;
        if (comboCount >= COMBO_T1) return 1.5;
        return 1.0;
    }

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
            comboCount += 1;
            double mult = multiplier(comboCount);
            total += (int) Math.floor(PER_CORRECT * mult);
            if (mult > 1.0) {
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
