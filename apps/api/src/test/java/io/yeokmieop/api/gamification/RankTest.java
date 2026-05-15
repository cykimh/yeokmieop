package io.yeokmieop.api.gamification;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RankTest {

    @Test
    void boundary_levels_map_to_expected_ranks() {
        assertThat(Rank.forLevel(1)).isEqualTo(Rank.COMMONER);
        assertThat(Rank.forLevel(5)).isEqualTo(Rank.COMMONER);
        assertThat(Rank.forLevel(6)).isEqualTo(Rank.HYANGNI);
        assertThat(Rank.forLevel(10)).isEqualTo(Rank.HYANGNI);
        assertThat(Rank.forLevel(11)).isEqualTo(Rank.HYEONGAM);
        assertThat(Rank.forLevel(15)).isEqualTo(Rank.HYEONGAM);
        assertThat(Rank.forLevel(16)).isEqualTo(Rank.GUNSU);
        assertThat(Rank.forLevel(20)).isEqualTo(Rank.GUNSU);
        assertThat(Rank.forLevel(21)).isEqualTo(Rank.GWANCHALSA);
        assertThat(Rank.forLevel(25)).isEqualTo(Rank.GWANCHALSA);
        assertThat(Rank.forLevel(26)).isEqualTo(Rank.PANSEO);
        assertThat(Rank.forLevel(30)).isEqualTo(Rank.PANSEO);
        assertThat(Rank.forLevel(31)).isEqualTo(Rank.YEONGUIJEONG);
        assertThat(Rank.forLevel(999)).isEqualTo(Rank.YEONGUIJEONG);
    }

    @Test
    void display_names_are_korean_offices() {
        assertThat(Rank.COMMONER.displayName()).isEqualTo("백성");
        assertThat(Rank.HYANGNI.displayName()).isEqualTo("향리");
        assertThat(Rank.HYEONGAM.displayName()).isEqualTo("현감");
        assertThat(Rank.GUNSU.displayName()).isEqualTo("군수");
        assertThat(Rank.GWANCHALSA.displayName()).isEqualTo("관찰사");
        assertThat(Rank.PANSEO.displayName()).isEqualTo("판서");
        assertThat(Rank.YEONGUIJEONG.displayName()).isEqualTo("영의정");
    }

    @Test
    void next_rank_progression() {
        assertThat(Rank.COMMONER.next()).isEqualTo(Rank.HYANGNI);
        assertThat(Rank.COMMONER.nextRankAtLevel()).isEqualTo(6);
        assertThat(Rank.GWANCHALSA.next()).isEqualTo(Rank.PANSEO);
        assertThat(Rank.GWANCHALSA.nextRankAtLevel()).isEqualTo(26);
        assertThat(Rank.PANSEO.next()).isEqualTo(Rank.YEONGUIJEONG);
        assertThat(Rank.PANSEO.nextRankAtLevel()).isEqualTo(31);
    }

    @Test
    void top_rank_has_no_next() {
        assertThat(Rank.YEONGUIJEONG.next()).isNull();
        assertThat(Rank.YEONGUIJEONG.nextRankAtLevel()).isNull();
    }
}
