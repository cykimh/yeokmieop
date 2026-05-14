package io.yeokmieop.api.attempt;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quiz_sessions")
public class QuizSession {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "user_id", nullable = false, columnDefinition = "uuid")
    private UUID userId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "question_count", nullable = false)
    private short questionCount;

    @Column(name = "correct_count")
    private Short correctCount;

    @Column(name = "total_time_ms")
    private Integer totalTimeMs;

    @Column(name = "exp_gained")
    private Integer expGained;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    protected QuizSession() {}

    public QuizSession(UUID userId, Long categoryId, int questionCount) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.questionCount = (short) questionCount;
    }

    public void complete(int correct, int totalTimeMs, int expGained) {
        if (this.completedAt != null) {
            throw new IllegalStateException("Session already completed");
        }
        this.correctCount = (short) correct;
        this.totalTimeMs = totalTimeMs;
        this.expGained = expGained;
        this.completedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public Long getCategoryId() { return categoryId; }
    public short getQuestionCount() { return questionCount; }
    public Short getCorrectCount() { return correctCount; }
    public Integer getTotalTimeMs() { return totalTimeMs; }
    public Integer getExpGained() { return expGained; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
}
