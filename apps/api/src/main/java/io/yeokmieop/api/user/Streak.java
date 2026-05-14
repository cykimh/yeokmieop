package io.yeokmieop.api.user;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "streaks")
public class Streak {

    @Id
    @Column(name = "user_id", columnDefinition = "uuid")
    private UUID userId;

    @Column(name = "current_streak", nullable = false)
    private short currentStreak = 0;

    @Column(name = "longest_streak", nullable = false)
    private short longestStreak = 0;

    @Column(name = "last_active_date")
    private LocalDate lastActiveDate;

    protected Streak() {}

    public Streak(UUID userId) { this.userId = userId; }

    /** 오늘 활동을 기록한다. 어제 활동이면 +1, 2일 이상 결석이면 1로 리셋. 같은 날 호출은 멱등. */
    public void markActive(LocalDate today) {
        if (lastActiveDate == null) {
            this.currentStreak = 1;
        } else if (lastActiveDate.equals(today)) {
            // 멱등
        } else if (lastActiveDate.plusDays(1).equals(today)) {
            this.currentStreak += 1;
        } else {
            this.currentStreak = 1;
        }
        if (currentStreak > longestStreak) {
            this.longestStreak = currentStreak;
        }
        this.lastActiveDate = today;
    }

    public UUID getUserId() { return userId; }
    public short getCurrentStreak() { return currentStreak; }
    public short getLongestStreak() { return longestStreak; }
    public LocalDate getLastActiveDate() { return lastActiveDate; }
}
