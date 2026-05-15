package io.yeokmieop.api.user;

import io.yeokmieop.api.gamification.Rank;

import java.time.LocalDate;
import java.util.UUID;

public final class UserDtos {
    private UserDtos() {}

    public record MeView(
            UUID id,
            String email,
            String nickname,
            int level,
            int exp,
            String rankCode,
            String rankName,
            Integer nextRankAtLevel
    ) {
        static MeView of(User u) {
            Rank rank = Rank.forLevel(u.getLevel());
            return new MeView(
                    u.getId(), u.getEmail(), u.getNickname(), u.getLevel(), u.getExp(),
                    rank.name(), rank.displayName(), rank.nextRankAtLevel()
            );
        }
    }

    public record StatsView(int str, int intelligence, int vit) {
        static StatsView of(UserStat s) {
            return new StatsView(s.getStr(), s.getIntelligence(), s.getVit());
        }
    }

    public record StreakView(int current, int longest, LocalDate lastActiveDate) {
        static StreakView of(Streak s) {
            return new StreakView(s.getCurrentStreak(), s.getLongestStreak(), s.getLastActiveDate());
        }
    }

    public record BadgeView(String code, String name, String icon) {}

    public record ActivityDay(LocalDate date, long count) {}
}
