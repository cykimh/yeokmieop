package io.yeokmieop.api.gamification;

import io.yeokmieop.api.user.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LevelServiceTest {

    private final LevelService svc = new LevelService();

    @Test
    void threshold_table_matches_PRD() {
        assertThat(svc.threshold(1)).isEqualTo(100);
        assertThat(svc.threshold(2)).isEqualTo(282);  // floor(100 * 2^1.5) = 282
        assertThat(svc.threshold(3)).isEqualTo(519);
        assertThat(svc.threshold(4)).isEqualTo(800);
    }

    @Test
    void applyExp_does_not_level_up_below_threshold() {
        User u = new User("a@b.c", "nick", "hash");
        var r = svc.applyExp(u, 50);
        assertThat(r.leveledUp()).isFalse();
        assertThat(u.getLevel()).isEqualTo(1);
        assertThat(u.getExp()).isEqualTo(50);
    }

    @Test
    void applyExp_levels_up_once() {
        User u = new User("a@b.c", "nick", "hash");
        var r = svc.applyExp(u, 100);
        assertThat(r.leveledUp()).isTrue();
        assertThat(u.getLevel()).isEqualTo(2);
        assertThat(u.getExp()).isEqualTo(0);
    }

    @Test
    void applyExp_can_skip_levels_with_huge_gain() {
        User u = new User("a@b.c", "nick", "hash");
        var r = svc.applyExp(u, 100 + 282 + 10);  // 1→2→3, exp 10 remain
        assertThat(r.previousLevel()).isEqualTo(1);
        assertThat(r.newLevel()).isEqualTo(3);
        assertThat(u.getExp()).isEqualTo(10);
    }

    @Test
    void applyExp_carries_over_excess_exp() {
        User u = new User("a@b.c", "nick", "hash");
        svc.applyExp(u, 150);  // 100 소진, 50 이월
        assertThat(u.getLevel()).isEqualTo(2);
        assertThat(u.getExp()).isEqualTo(50);
    }
}
