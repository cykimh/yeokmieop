package io.yeokmieop.api.question;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("""
           SELECT q FROM Question q
           WHERE q.categoryId = :categoryId
             AND (:difficulty IS NULL OR q.difficulty = :difficulty)
           ORDER BY RANDOM()
           """)
    List<Question> sample(Long categoryId, Short difficulty, Limit limit);
}
