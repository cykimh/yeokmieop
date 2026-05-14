package io.yeokmieop.api.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.yeokmieop.api.attempt.AttemptLogRepository;
import io.yeokmieop.api.auth.CurrentUserId;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.gamification.Badge;
import io.yeokmieop.api.gamification.BadgeRepository;
import io.yeokmieop.api.gamification.UserBadge;
import io.yeokmieop.api.gamification.UserBadgeRepository;
import io.yeokmieop.api.user.UserDtos.ActivityDay;
import io.yeokmieop.api.user.UserDtos.BadgeView;
import io.yeokmieop.api.user.UserDtos.MeView;
import io.yeokmieop.api.user.UserDtos.StatsView;
import io.yeokmieop.api.user.UserDtos.StreakView;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users/me")
@Tag(name = "User")
public class UserController {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final UserRepository users;
    private final UserStatRepository stats;
    private final StreakRepository streaks;
    private final BadgeRepository badges;
    private final UserBadgeRepository userBadges;
    private final AttemptLogRepository attempts;
    private final Clock clock;

    public UserController(UserRepository users, UserStatRepository stats, StreakRepository streaks,
                          BadgeRepository badges, UserBadgeRepository userBadges,
                          AttemptLogRepository attempts, Clock clock) {
        this.users = users;
        this.stats = stats;
        this.streaks = streaks;
        this.badges = badges;
        this.userBadges = userBadges;
        this.attempts = attempts;
        this.clock = clock;
    }

    @GetMapping
    @Operation(summary = "내 프로필")
    @Transactional(readOnly = true)
    public MeView me() {
        UUID id = CurrentUserId.require();
        return users.findById(id).map(MeView::of)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "사용자가 없습니다."));
    }

    @GetMapping("/stats")
    @Operation(summary = "내 스탯 (레이더 차트용)")
    @Transactional(readOnly = true)
    public StatsView myStats() {
        return stats.findById(CurrentUserId.require()).map(StatsView::of)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "STATS_NOT_FOUND", "스탯이 없습니다."));
    }

    @GetMapping("/streak")
    @Operation(summary = "내 streak")
    @Transactional(readOnly = true)
    public StreakView myStreak() {
        return streaks.findById(CurrentUserId.require()).map(StreakView::of)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "STREAK_NOT_FOUND", "streak이 없습니다."));
    }

    @GetMapping("/badges")
    @Operation(summary = "내 뱃지 목록")
    @Transactional(readOnly = true)
    public List<BadgeView> myBadges() {
        UUID userId = CurrentUserId.require();
        List<UserBadge> owned = userBadges.findByUserId(userId);
        if (owned.isEmpty()) return List.of();
        List<Long> ids = owned.stream().map(UserBadge::getBadgeId).toList();
        Map<Long, Badge> byId = badges.findAllById(ids).stream()
                .collect(java.util.stream.Collectors.toMap(Badge::getId, b -> b));
        return owned.stream()
                .map(ub -> byId.get(ub.getBadgeId()))
                .filter(java.util.Objects::nonNull)
                .map(b -> new BadgeView(b.getCode(), b.getName(), b.getIcon()))
                .toList();
    }

    @GetMapping("/activity")
    @Operation(summary = "최근 N일 일별 풀이 수 (KST 기준)")
    @Transactional(readOnly = true)
    public List<ActivityDay> myActivity(@RequestParam(defaultValue = "30") int days) {
        int bounded = Math.max(1, Math.min(days, 90));
        UUID userId = CurrentUserId.require();
        LocalDate from = LocalDate.now(clock.withZone(KST)).minusDays(bounded - 1L);
        var since = from.atStartOfDay(KST).toInstant();
        return attempts.dailyActivity(userId, since).stream()
                .map(r -> new ActivityDay(r.getDay(), r.getCnt()))
                .toList();
    }
}
