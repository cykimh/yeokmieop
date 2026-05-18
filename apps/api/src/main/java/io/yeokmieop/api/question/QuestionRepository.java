package io.yeokmieop.api.question;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("""
           SELECT q FROM Question q
           WHERE q.categoryId = :categoryId
             AND (:difficulty IS NULL OR q.difficulty = :difficulty)
           ORDER BY RANDOM()
           """)
    List<Question> sample(Long categoryId, Short difficulty, Limit limit);

    /** 여러 카테고리 교차 무작위 추출 (멀티 시대 / 랜덤 출발용). */
    @Query("""
           SELECT q FROM Question q
           WHERE q.categoryId IN :categoryIds
             AND (:difficulty IS NULL OR q.difficulty = :difficulty)
           ORDER BY RANDOM()
           """)
    List<Question> sampleAcross(@Param("categoryIds") Collection<Long> categoryIds,
                                Short difficulty, Limit limit);

    /** 문항별 전체 시도 수 / 정답 수. 시도 기록이 있는 문항만 반환. */
    @Query(value = """
            SELECT question_id AS questionId,
                   COUNT(*) AS total,
                   COUNT(*) FILTER (WHERE is_correct) AS correct
            FROM attempt_logs
            WHERE question_id IN (:ids)
            GROUP BY question_id
            """, nativeQuery = true)
    List<QuestionStatRow> correctRates(@Param("ids") Collection<Long> ids);

    interface QuestionStatRow {
        Long getQuestionId();
        long getTotal();
        long getCorrect();
    }
}
