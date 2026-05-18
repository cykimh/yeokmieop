package io.yeokmieop.api.gamification;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExpRulesTest {

    @Test
    void all_wrong_yields_zero() {
        var r = ExpRules.calculate(List.of(false, false, false), false);
        assertThat(r.total()).isZero();
        assertThat(r.comboBonuses()).isZero();
    }

    @Test
    void three_consecutive_triggers_x15_on_third() {
        // c1=10, c2=10, c3=15(×1.5) = 35
        var r = ExpRules.calculate(List.of(true, true, true), false);
        assertThat(r.total()).isEqualTo(35);
        assertThat(r.comboBonuses()).isEqualTo(1);
    }

    @Test
    void five_consecutive_tiered() {
        // 10 + 10 + 15 + 15 + 20(×2) = 70
        var r = ExpRules.calculate(List.of(true, true, true, true, true), false);
        assertThat(r.total()).isEqualTo(70);
        assertThat(r.comboBonuses()).isEqualTo(3);   // c3,c4,c5
    }

    @Test
    void combo_resets_on_wrong() {
        // T T T T : 10+10+15+15 = 50 (combo 2)
        // F       : reset
        // T T T T T: 10+10+15+15+20 = 70 (combo 3)
        var r = ExpRules.calculate(
                List.of(true, true, true, true, false, true, true, true, true, true),
                false
        );
        assertThat(r.total()).isEqualTo(120);
        assertThat(r.comboBonuses()).isEqualTo(5);
    }

    @Test
    void ten_consecutive_tiered() {
        // 10+10+15+15+20+20+20+20+20+30 = 180
        var r = ExpRules.calculate(
                List.of(true, true, true, true, true, true, true, true, true, true),
                false
        );
        assertThat(r.total()).isEqualTo(180);
        assertThat(r.comboBonuses()).isEqualTo(8);   // c3..c10
    }

    @Test
    void new_category_first_correct_awards_bonus_once() {
        // 35 (3연속 티어) + 20 (신규 카테고리)
        var r = ExpRules.calculate(List.of(true, true, true), true);
        assertThat(r.total()).isEqualTo(55);
        assertThat(r.newCategoryAwarded()).isTrue();
    }

    @Test
    void new_category_bonus_not_awarded_if_all_wrong() {
        var r = ExpRules.calculate(List.of(false, false), true);
        assertThat(r.total()).isZero();
        assertThat(r.newCategoryAwarded()).isFalse();
    }
}
