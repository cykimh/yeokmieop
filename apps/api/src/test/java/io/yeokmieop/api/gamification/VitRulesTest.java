package io.yeokmieop.api.gamification;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VitRulesTest {

    @Test
    void zero_streak_zero_solved() {
        assertThat(VitRules.compute(0, 0)).isZero();
    }

    @Test
    void formula_is_streak_times_2_plus_solved() {
        assertThat(VitRules.compute(3, 10)).isEqualTo(16);
    }

    @Test
    void clamps_to_100() {
        assertThat(VitRules.compute(50, 50)).isEqualTo(100);
        assertThat(VitRules.compute(100, 100)).isEqualTo(100);
    }

    @Test
    void clamps_to_zero_on_negative_inputs() {
        assertThat(VitRules.compute(-5, -5)).isZero();
    }
}
