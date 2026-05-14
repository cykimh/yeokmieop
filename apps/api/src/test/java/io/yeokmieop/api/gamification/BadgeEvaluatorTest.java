package io.yeokmieop.api.gamification;

import io.yeokmieop.api.user.UserStat;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BadgeEvaluatorTest {

    private final BadgeEvaluator evaluator = new BadgeEvaluator();

    @Test
    void first_session_awards_FIRST_QUIZ() {
        var ctx = new BadgeEvaluator.EvaluationContext(
                true, (short) 1, 10, 5, stats(10, 10, 10),
                LocalTime.of(13, 0), 0, Set.of()
        );
        assertThat(evaluator.evaluate(ctx)).contains("FIRST_QUIZ");
    }

    @Test
    void perfect_10_requires_10_correct_in_10() {
        var ctx = new BadgeEvaluator.EvaluationContext(
                false, (short) 1, 10, 10, stats(10, 10, 10),
                LocalTime.of(13, 0), 0, Set.of()
        );
        assertThat(evaluator.evaluate(ctx)).contains("PERFECT_10");
    }

    @Test
    void perfect_10_not_awarded_for_9_correct() {
        var ctx = new BadgeEvaluator.EvaluationContext(
                false, (short) 1, 10, 9, stats(10, 10, 10),
                LocalTime.of(13, 0), 0, Set.of()
        );
        assertThat(evaluator.evaluate(ctx)).doesNotContain("PERFECT_10");
    }

    @Test
    void streak_7_at_seven_days() {
        var ctx = new BadgeEvaluator.EvaluationContext(
                false, (short) 7, 5, 3, stats(10, 10, 10),
                LocalTime.of(13, 0), 0, Set.of()
        );
        assertThat(evaluator.evaluate(ctx)).contains("STREAK_7");
    }

    @Test
    void STR_70_at_threshold() {
        var ctx = new BadgeEvaluator.EvaluationContext(
                false, (short) 1, 5, 5, stats(70, 50, 50),
                LocalTime.of(13, 0), 0, Set.of()
        );
        assertThat(evaluator.evaluate(ctx)).contains("STR_70");
    }

    @Test
    void NIGHT_OWL_requires_3_night_sessions() {
        var inside = new BadgeEvaluator.EvaluationContext(
                false, (short) 1, 5, 3, stats(10, 10, 10),
                LocalTime.of(2, 0), 3, Set.of()
        );
        assertThat(evaluator.evaluate(inside)).contains("NIGHT_OWL");

        var notYet = new BadgeEvaluator.EvaluationContext(
                false, (short) 1, 5, 3, stats(10, 10, 10),
                LocalTime.of(2, 0), 2, Set.of()
        );
        assertThat(evaluator.evaluate(notYet)).doesNotContain("NIGHT_OWL");
    }

    @Test
    void already_owned_badges_are_not_reawarded() {
        var ctx = new BadgeEvaluator.EvaluationContext(
                true, (short) 7, 10, 10, stats(70, 10, 10),
                LocalTime.of(2, 0), 3,
                Set.of("FIRST_QUIZ", "STREAK_7", "PERFECT_10", "STR_70", "NIGHT_OWL")
        );
        assertThat(evaluator.evaluate(ctx)).isEmpty();
    }

    private static UserStat stats(int str, int intel, int vit) {
        UserStat s = new UserStat(UUID.randomUUID());
        s.apply(str, intel, vit);
        return s;
    }
}
