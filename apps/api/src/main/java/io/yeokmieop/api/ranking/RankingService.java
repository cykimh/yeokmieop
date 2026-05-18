package io.yeokmieop.api.ranking;

import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.ranking.RankingDtos.RankingEntry;
import io.yeokmieop.api.ranking.RankingDtos.RankingPage;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

@Service
public class RankingService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int PAGE_SIZE = 20;

    private final RankingRepository ranking;
    private final Clock clock;

    public RankingService(RankingRepository ranking, Clock clock) {
        this.ranking = ranking;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public RankingPage page(UUID me, String season, int page) {
        YearMonth ym = parseSeason(season);
        Instant from = ym.atDay(1).atStartOfDay(KST).toInstant();
        Instant to = ym.plusMonths(1).atDay(1).atStartOfDay(KST).toInstant();
        int p = Math.max(0, page);

        List<RankingEntry> entries = ranking.page(from, to, PAGE_SIZE, p * PAGE_SIZE).stream()
                .map(r -> new RankingEntry(
                        (int) r.getRank(), r.getNickname(), r.getLevel(), r.getExp(),
                        r.getUserId().equals(me)))
                .toList();

        long total = ranking.countActive(from, to);

        RankingEntry meEntry = ranking.selfRank(from, to, me)
                .map(r -> new RankingEntry(
                        (int) r.getRank(), r.getNickname(), r.getLevel(), r.getExp(), true))
                .orElse(null);

        return new RankingPage(ym.toString(), p, PAGE_SIZE, total, entries, meEntry);
    }

    private YearMonth parseSeason(String season) {
        if (season == null || season.isBlank()) {
            return YearMonth.now(clock.withZone(KST));
        }
        try {
            return YearMonth.parse(season);
        } catch (DateTimeParseException e) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "INVALID_SEASON",
                    "시즌 형식은 yyyy-MM 이어야 합니다.");
        }
    }
}
