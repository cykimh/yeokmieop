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

    /**
     * 자정 배치에서 호출. today 기준 결석일에 따라 분기.
     * - 결석 0일 (오늘 활동 있음): no-op
     * - 결석 1일 (어제까지 활동): no-op (streak 유지, VIT 감점은 호출자가 처리)
     * - 결석 2일+ : streak를 0으로 리셋
     *
     * 반환: streak가 변동되었으면 true.
     */
    public boolean applyAbsence(LocalDate today) {
        if (lastActiveDate == null) return false;
        long daysSince = today.toEpochDay() - lastActiveDate.toEpochDay();
        if (daysSince >= 2 && currentStreak > 0) {
            this.currentStreak = 0;
            return true;
        }
        return false;
    }

    /** today 기준 결석 일수. lastActiveDate 없으면 -1. */
    public long daysSinceLastActive(LocalDate today) {
        if (lastActiveDate == null) return -1;
        return today.toEpochDay() - lastActiveDate.toEpochDay();
    }

    public UUID getUserId() { return userId; }
    public short getCurrentStreak() { return currentStreak; }
    public short getLongestStreak() { return longestStreak; }
    public LocalDate getLastActiveDate() { return lastActiveDate; }
}
