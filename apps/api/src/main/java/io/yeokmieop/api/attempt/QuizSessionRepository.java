package io.yeokmieop.api.attempt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface QuizSessionRepository extends JpaRepository<QuizSession, UUID> {
    long countByUserId(UUID userId);
    long countByUserIdAndCompletedAtIsNotNull(UUID userId);
}
