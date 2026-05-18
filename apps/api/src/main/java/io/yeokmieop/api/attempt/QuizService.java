package io.yeokmieop.api.attempt;

import io.yeokmieop.api.attempt.QuizDtos.AttemptDetail;
import io.yeokmieop.api.attempt.QuizDtos.AttemptInput;
import io.yeokmieop.api.attempt.QuizDtos.BadgeView;
import io.yeokmieop.api.attempt.QuizDtos.CompleteSessionRequest;
import io.yeokmieop.api.attempt.QuizDtos.CompleteSessionResponse;
import io.yeokmieop.api.attempt.QuizDtos.SessionSummary;
import io.yeokmieop.api.attempt.QuizDtos.StartSessionRequest;
import io.yeokmieop.api.attempt.QuizDtos.StartSessionResponse;
import io.yeokmieop.api.attempt.QuizDtos.StatsDiff;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.gamification.Badge;
import io.yeokmieop.api.gamification.BadgeEvaluator;
import io.yeokmieop.api.gamification.BadgeRepository;
import io.yeokmieop.api.gamification.ExpRules;
import io.yeokmieop.api.gamification.LevelService;
import io.yeokmieop.api.gamification.StatCalculator;
import io.yeokmieop.api.gamification.StatCalculator.AttemptSample;
import io.yeokmieop.api.gamification.UserBadge;
import io.yeokmieop.api.gamification.UserBadgeRepository;
import io.yeokmieop.api.gamification.VitRules;
import io.yeokmieop.api.question.Question;
import io.yeokmieop.api.question.QuestionRepository;
import io.yeokmieop.api.user.Streak;
import io.yeokmieop.api.user.StreakRepository;
import io.yeokmieop.api.user.User;
import io.yeokmieop.api.user.UserRepository;
import io.yeokmieop.api.user.UserStat;
import io.yeokmieop.api.user.UserStatRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class QuizService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final QuizSessionRepository sessions;
    private final AttemptLogRepository attempts;
    private final QuestionRepository questions;
    private final UserRepository users;
    private final UserStatRepository stats;
    private final StreakRepository streaks;
    private final BadgeRepository badges;
    private final UserBadgeRepository userBadges;
    private final LevelService levelService;
    private final StatCalculator statCalculator;
    private final BadgeEvaluator badgeEvaluator;
    private final Clock clock;

    public QuizService(QuizSessionRepository sessions, AttemptLogRepository attempts,
                       QuestionRepository questions, UserRepository users, UserStatRepository stats,
                       StreakRepository streaks, BadgeRepository badges, UserBadgeRepository userBadges,
                       LevelService levelService, StatCalculator statCalculator,
                       BadgeEvaluator badgeEvaluator, Clock clock) {
        this.sessions = sessions;
        this.attempts = attempts;
        this.questions = questions;
        this.users = users;
        this.stats = stats;
        this.streaks = streaks;
        this.badges = badges;
        this.userBadges = userBadges;
        this.levelService = levelService;
        this.statCalculator = statCalculator;
        this.badgeEvaluator = badgeEvaluator;
        this.clock = clock;
    }

    @Transactional
    public StartSessionResponse start(UUID userId, StartSessionRequest req) {
        QuizSession s = new QuizSession(userId, req.categoryId(), req.questionCount());
        sessions.save(s);
        return new StartSessionResponse(s.getId(), s.getCategoryId(), s.getQuestionCount());
    }

    /**
     * 결과 페이지에서 풀이별 상세를 보여주기 위한 조회.
     * 본인 세션만 접근 가능, 완료된 세션만 의미가 있음(미완료여도 부분 조회는 허용).
     */
    @Transactional(readOnly = true)
    public List<AttemptDetail> getSessionDetail(UUID userId, UUID sessionId) {
        QuizSession session = sessions.findById(sessionId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "세션을 찾을 수 없습니다."));
        if (!session.getUserId().equals(userId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "다른 사용자의 세션입니다.");
        }

        List<AttemptLog> logs = attempts.findBySessionId(sessionId);
        if (logs.isEmpty()) return List.of();

        List<Long> qIds = logs.stream().map(AttemptLog::getQuestionId).distinct().toList();
        Map<Long, Question> qById = new HashMap<>();
        for (Question q : questions.findAllById(qIds)) qById.put(q.getId(), q);

        Map<Long, Integer> rateById = new HashMap<>();
        for (var row : questions.correctRates(qIds)) {
            long total = row.getTotal();
            if (total > 0) {
                rateById.put(row.getQuestionId(),
                        (int) Math.round(row.getCorrect() * 100.0 / total));
            }
        }

        return logs.stream()
                .map(log -> {
                    Question q = qById.get(log.getQuestionId());
                    String expl = q == null ? null : q.getExplanation();
                    boolean cached = expl != null && !expl.isBlank();
                    return new AttemptDetail(
                            log.getQuestionId(),
                            q == null ? "" : q.getContent(),
                            q == null ? List.of() : q.getOptions(),
                            q == null ? (short) -1 : q.getAnswerIdx(),
                            log.getSelectedIdx(),
                            log.isCorrect(),
                            q == null ? (short) 1 : q.getDifficulty(),
                            cached,
                            cached ? expl : null,
                            rateById.get(log.getQuestionId())
                    );
                })
                .toList();
    }

    @Transactional
    public CompleteSessionResponse complete(UUID userId, UUID sessionId, CompleteSessionRequest req) {
        QuizSession session = sessions.findById(sessionId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "세션을 찾을 수 없습니다."));
        if (!session.getUserId().equals(userId)) {
            throw new DomainException(HttpStatus.FORBIDDEN, "FORBIDDEN", "다른 사용자의 세션입니다.");
        }
        if (session.getCompletedAt() != null) {
            throw new DomainException(HttpStatus.CONFLICT, "ALREADY_COMPLETED", "이미 완료된 세션입니다.");
        }

        Map<Long, Question> qMap = loadQuestions(req);
        long sessionsBefore = sessions.countByUserId(userId);
        // start()가 현재 세션을 미리 저장하므로 countByUserId는 항상 ≥1.
        // 첫 세션 판정은 "완료된" 세션 수로 — 현재 세션은 아직 미완료(completedAt=null).
        long completedBefore = sessions.countByUserIdAndCompletedAtIsNotNull(userId);

        // 1) 정답 판정 + 풀이 기록 + 샘플 수집
        List<Boolean> correctness = new ArrayList<>(req.attempts().size());
        List<AttemptSample> samples = new ArrayList<>(req.attempts().size());
        int totalTimeMs = 0;
        int correctCount = 0;
        for (AttemptInput a : req.attempts()) {
            Question q = qMap.get(a.questionId());
            if (q == null) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "UNKNOWN_QUESTION",
                        "세션과 무관한 문항이 포함되었습니다.");
            }
            boolean correct = q.isCorrect(a.selectedIdx());
            attempts.save(new AttemptLog(sessionId, userId, q.getId(), a.selectedIdx(), correct, a.timeSpentMs()));
            correctness.add(correct);
            samples.add(new AttemptSample(correct, q.getDifficulty(), a.timeSpentMs()));
            totalTimeMs += a.timeSpentMs();
            if (correct) correctCount += 1;
        }

        // 2) 경험치 계산 + 사용자에 반영
        var expOutcome = ExpRules.calculate(correctness, false);
        User user = users.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "사용자 없음"));
        var levelUp = levelService.applyExp(user, expOutcome.total());

        // 3) 스탯 갱신 (STR/INT 세션 기반, VIT는 streak 갱신 후 재계산)
        UserStat stat = stats.findById(userId)
                .orElseThrow(() -> new IllegalStateException("user_stats missing for " + userId));
        var prev = new int[]{ stat.getStr(), stat.getIntelligence(), stat.getVit() };
        var delta = statCalculator.forSession(stat, samples);

        // 4) Streak 갱신
        LocalDate today = LocalDate.now(clock.withZone(KST));
        Streak streak = streaks.findById(userId)
                .orElseThrow(() -> new IllegalStateException("streak missing for " + userId));
        streak.markActive(today);

        // 5) VIT 재계산 (오늘 누적 풀이 수 = attempt_logs 기준)
        long todaySolved = attempts.countByUserIdAndAttemptedAtAfter(userId, today.atStartOfDay(KST).toInstant());
        int newVit = VitRules.compute(streak.getCurrentStreak(), (int) todaySolved);

        stat.apply(stat.getStr() + delta.strDelta(),
                stat.getIntelligence() + delta.intDelta(),
                newVit);

        // 6) 세션 마무리
        session.complete(correctCount, totalTimeMs, expOutcome.total());

        // 7) 뱃지 판정
        Set<String> ownedCodes = ownedBadgeCodes(userId);
        long nightCount = sessionsBefore + 1; // 본 호출에서는 야간 누적 정확히 알 수 없어 보수적으로 전체 세션 수 사용
        var badgeCtx = new BadgeEvaluator.EvaluationContext(
                completedBefore == 0,
                streak.getCurrentStreak(),
                req.attempts().size(),
                correctCount,
                stat,
                LocalTime.now(clock.withZone(KST)),
                (int) nightCount,
                ownedCodes
        );
        List<BadgeView> newBadges = persistAwarded(userId, badgeEvaluator.evaluate(badgeCtx));

        return new CompleteSessionResponse(
                new SessionSummary(correctCount, expOutcome.total(), levelUp.leveledUp(), levelUp.newLevel()),
                new StatsDiff(stat.getStr() - prev[0], stat.getIntelligence() - prev[1], stat.getVit() - prev[2]),
                newBadges
        );
    }

    private Map<Long, Question> loadQuestions(CompleteSessionRequest req) {
        List<Long> ids = req.attempts().stream().map(AttemptInput::questionId).distinct().toList();
        var found = questions.findAllById(ids);
        if (found.size() != ids.size()) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "UNKNOWN_QUESTION", "존재하지 않는 문항이 포함되었습니다.");
        }
        Map<Long, Question> map = new HashMap<>(found.size());
        for (Question q : found) map.put(q.getId(), q);
        return map;
    }

    private Set<String> ownedBadgeCodes(UUID userId) {
        var owned = userBadges.findByUserId(userId);
        if (owned.isEmpty()) return Set.of();
        List<Long> ids = owned.stream().map(UserBadge::getBadgeId).toList();
        Set<String> codes = new HashSet<>();
        for (Badge b : badges.findAllById(ids)) codes.add(b.getCode());
        return codes;
    }

    private List<BadgeView> persistAwarded(UUID userId, List<String> codes) {
        if (codes.isEmpty()) return List.of();
        var fresh = badges.findAllByCodeIn(codes);
        for (Badge b : fresh) userBadges.save(new UserBadge(userId, b.getId()));
        return fresh.stream().map(b -> new BadgeView(b.getCode(), b.getName())).toList();
    }
}
