package io.yeokmieop.api.attempt;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AttemptLogRepository extends JpaRepository<AttemptLog, Long> {

    List<AttemptLog> findBySessionId(UUID sessionId);

    long countByUserIdAndAttemptedAtAfter(UUID userId, Instant after);

    /** KST 기준 일자별 풀이 수. 활동 있던 날만 반환. */
    @Query(value = """
            SELECT DATE(attempted_at AT TIME ZONE 'Asia/Seoul') AS day,
                   COUNT(*) AS cnt
            FROM attempt_logs
            WHERE user_id = :userId
              AND attempted_at >= :since
            GROUP BY day
            ORDER BY day DESC
            """, nativeQuery = true)
    List<DailyActivityRow> dailyActivity(@Param("userId") UUID userId,
                                         @Param("since") Instant since);

    interface DailyActivityRow {
        LocalDate getDay();
        long getCnt();
    }
}
