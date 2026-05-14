package io.yeokmieop.api.gamification;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExpRulesTest {

    @Test
    void all_wrong_yields_zero() {
        var r = ExpRules.calculate(List.of(false, false, false), false);
        assertThat(r.total()).isZero();
    }

    @Test
    void each_correct_grants_10() {
        var r = ExpRules.calculate(List.of(true, true, true), false);
        assertThat(r.total()).isEqualTo(30);
        assertThat(r.comboBonuses()).isZero();
    }

    @Test
    void five_consecutive_correct_adds_combo_bonus() {
        var r = ExpRules.calculate(List.of(true, true, true, true, true), false);
        // 50 + 5 (combo)
        assertThat(r.total()).isEqualTo(55);
        assertThat(r.comboBonuses()).isEqualTo(1);
    }

    @Test
    void combo_resets_on_wrong() {
        // T T T T F T T T T T  →  4*10 + 0 + 5*10 + 5(combo) = 95
        var r = ExpRules.calculate(
                List.of(true, true, true, true, false, true, true, true, true, true),
                false
        );
        assertThat(r.total()).isEqualTo(95);
        assertThat(r.comboBonuses()).isEqualTo(1);
    }

    @Test
    void ten_consecutive_correct_grants_two_combos() {
        var r = ExpRules.calculate(
                List.of(true, true, true, true, true, true, true, true, true, true),
                false
        );
        // 100 + 5 + 5
        assertThat(r.total()).isEqualTo(110);
        assertThat(r.comboBonuses()).isEqualTo(2);
    }

    @Test
    void new_category_first_correct_awards_bonus_once() {
        var r = ExpRules.calculate(List.of(true, true, true), true);
        // 30 + 20
        assertThat(r.total()).isEqualTo(50);
        assertThat(r.newCategoryAwarded()).isTrue();
    }

    @Test
    void new_category_bonus_not_awarded_if_all_wrong() {
        var r = ExpRules.calculate(List.of(false, false), true);
        assertThat(r.total()).isZero();
        assertThat(r.newCategoryAwarded()).isFalse();
    }
}
