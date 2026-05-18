package io.yeokmieop.api.ranking;

import java.util.List;

public final class RankingDtos {
    private RankingDtos() {}

    public record RankingEntry(int rank, String nickname, int level, int exp, boolean isMe) {}

    public record RankingPage(
            String season,
            int page,
            int pageSize,
            long total,
            List<RankingEntry> entries,
            RankingEntry me
    ) {}
}
