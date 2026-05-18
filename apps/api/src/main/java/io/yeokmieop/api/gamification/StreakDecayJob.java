package io.yeokmieop.api.gamification;

import io.yeokmieop.api.user.Streak;
import io.yeokmieop.api.user.StreakRepository;
import io.yeokmieop.api.user.UserStat;
import io.yeokmieop.api.user.UserStatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * 자정+5분(KST)마다 미접속 사용자의 streak/VIT를 감쇠.
 *
 * 규칙 (PRD §5.3):
 * - 결석 0일 (오늘 활동): no-op
 * - 결석 1일 (어제까지 활동): VIT -10, streak 유지
 * - 결석 2일+: streak 0 + VIT 0
 *
 * 멱등성: 단일 인스턴스 가정. 다중 인스턴스에서는 ShedLock 도입 필요(v2).
 */
@Component
public class StreakDecayJob {

    private static final Logger log = LoggerFactory.getLogger(StreakDecayJob.class);
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final StreakRepository streaks;
    private final UserStatRepository userStats;
    private final Clock clock;

    public StreakDecayJob(StreakRepository streaks, UserStatRepository userStats, Clock clock) {
        this.streaks = streaks;
        this.userStats = userStats;
        this.clock = clock;
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Seoul")
    public void runDaily() {
        LocalDate today = LocalDate.now(clock.withZone(KST));
        int decayed = decay(today);
        log.info("StreakDecayJob ran for {} — {} rows affected", today, decayed);
    }

    /** 테스트 가능한 핵심 로직. 반환: 영향받은 행 수. */
    @Transactional
    public int decay(LocalDate today) {
        List<Streak> candidates = streaks.findByLastActiveDateLessThan(today);
        int affected = 0;
        for (Streak s : candidates) {
            long days = s.daysSinceLastActive(today);
            if (days <= 0) continue;

            UserStat stat = userStats.findById(s.getUserId()).orElse(null);
            if (stat == null) continue;

            if (days == 1) {
                // 결석 1일: VIT -10, streak 유지
                stat.apply(stat.getStr(), stat.getIntelligence(), stat.getVit() - 10);
                affected++;
            } else {
                // 결석 2일+: streak reset + VIT 0
                if (s.applyAbsence(today)) {
                    stat.apply(stat.getStr(), stat.getIntelligence(), 0);
                    affected++;
                }
            }
        }
        return affected;
    }
}
