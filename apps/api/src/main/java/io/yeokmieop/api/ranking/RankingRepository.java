package io.yeokmieop.api.ranking;

import io.yeokmieop.api.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 시즌(월) 랭킹 조회. 점수는 누적 users.level/exp, 시즌은 참여 필터
 * (해당 월에 attempt_logs ≥1건인 유저만 포함).
 */
public interface RankingRepository extends JpaRepository<User, UUID> {

    @Query(value = """
            SELECT u.id AS userId, u.nickname AS nickname,
                   u.level AS level, u.exp AS exp,
                   RANK() OVER (ORDER BY u.level DESC, u.exp DESC) AS rank
            FROM users u
            WHERE EXISTS (SELECT 1 FROM attempt_logs a
                          WHERE a.user_id = u.id
                            AND a.attempted_at >= :from AND a.attempted_at < :to)
            ORDER BY u.level DESC, u.exp DESC
            LIMIT :limit OFFSET :offset
            """, nativeQuery = true)
    List<RankingRow> page(@Param("from") Instant from, @Param("to") Instant to,
                          @Param("limit") int limit, @Param("offset") int offset);

    @Query(value = """
            SELECT COUNT(*) FROM users u
            WHERE EXISTS (SELECT 1 FROM attempt_logs a
                          WHERE a.user_id = u.id
                            AND a.attempted_at >= :from AND a.attempted_at < :to)
            """, nativeQuery = true)
    long countActive(@Param("from") Instant from, @Param("to") Instant to);

    @Query(value = """
            SELECT userId, nickname, level, exp, rank FROM (
              SELECT u.id AS userId, u.nickname AS nickname,
                     u.level AS level, u.exp AS exp,
                     RANK() OVER (ORDER BY u.level DESC, u.exp DESC) AS rank
              FROM users u
              WHERE EXISTS (SELECT 1 FROM attempt_logs a
                            WHERE a.user_id = u.id
                              AND a.attempted_at >= :from AND a.attempted_at < :to)
            ) ranked
            WHERE ranked.userId = :me
            """, nativeQuery = true)
    Optional<RankingRow> selfRank(@Param("from") Instant from, @Param("to") Instant to,
                                  @Param("me") UUID me);

    interface RankingRow {
        UUID getUserId();
        String getNickname();
        int getLevel();
        int getExp();
        long getRank();
    }
}
