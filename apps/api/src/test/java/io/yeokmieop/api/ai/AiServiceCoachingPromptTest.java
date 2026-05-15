package io.yeokmieop.api.ai;

import io.yeokmieop.api.user.Streak;
import io.yeokmieop.api.user.User;
import io.yeokmieop.api.user.UserStat;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiServiceCoachingPromptTest {

    @Test
    void prompt_contains_rank_and_progress_for_mid_level_user() {
        User u = mock(User.class);
        when(u.getNickname()).thenReturn("테스터");
        when(u.getLevel()).thenReturn(8);   // 향리 (Lv 6-10)
        when(u.getExp()).thenReturn(120);

        UserStat s = mock(UserStat.class);
        when(s.getStr()).thenReturn((short) 42);
        when(s.getIntelligence()).thenReturn((short) 55);
        when(s.getVit()).thenReturn((short) 30);

        Streak st = mock(Streak.class);
        when(st.getCurrentStreak()).thenReturn((short) 3);

        String prompt = AiService.buildCoachingPrompt(u, s, st);

        assertThat(prompt).contains("향리");
        assertThat(prompt).contains("Lv 8");
        // Lv 8 → 다음 관직 현감(Lv 11)까지 3레벨
        assertThat(prompt).contains("다음 관직(현감)까지 3레벨");
        assertThat(prompt).contains("STR=42");
        assertThat(prompt).contains("streak: 3일");
        assertThat(prompt).doesNotContain("자격증");
    }

    @Test
    void prompt_handles_top_rank_no_next() {
        User u = mock(User.class);
        when(u.getNickname()).thenReturn("정승");
        when(u.getLevel()).thenReturn(35);   // 영의정
        when(u.getExp()).thenReturn(500);

        String prompt = AiService.buildCoachingPrompt(u, null, null);

        assertThat(prompt).contains("영의정");
        assertThat(prompt).contains("최고 관직 도달");
        assertThat(prompt).doesNotContain("자격증");
    }

    @Test
    void prompt_uses_default_stats_when_missing() {
        User u = mock(User.class);
        when(u.getNickname()).thenReturn("새내기");
        when(u.getLevel()).thenReturn(1);
        when(u.getExp()).thenReturn(0);

        String prompt = AiService.buildCoachingPrompt(u, null, null);

        assertThat(prompt).contains("백성");
        assertThat(prompt).contains("STR=10");
        assertThat(prompt).contains("INT=10");
        assertThat(prompt).contains("VIT=10");
        assertThat(prompt).contains("streak: 0일");
    }
}
