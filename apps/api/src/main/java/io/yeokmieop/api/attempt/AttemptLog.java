package io.yeokmieop.api.attempt;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "attempt_logs")
public class AttemptLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false, columnDefinition = "uuid")
    private UUID sessionId;

    @Column(name = "user_id", nullable = false, columnDefinition = "uuid")
    private UUID userId;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "selected_idx", nullable = false)
    private short selectedIdx;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    @Column(name = "time_spent_ms", nullable = false)
    private int timeSpentMs;

    @Column(name = "attempted_at", nullable = false, updatable = false)
    private Instant attemptedAt = Instant.now();

    protected AttemptLog() {}

    public AttemptLog(UUID sessionId, UUID userId, Long questionId, int selectedIdx,
                      boolean correct, int timeSpentMs) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.questionId = questionId;
        this.selectedIdx = (short) selectedIdx;
        this.correct = correct;
        this.timeSpentMs = timeSpentMs;
    }

    public Long getId() { return id; }
    public UUID getSessionId() { return sessionId; }
    public UUID getUserId() { return userId; }
    public Long getQuestionId() { return questionId; }
    public short getSelectedIdx() { return selectedIdx; }
    public boolean isCorrect() { return correct; }
    public int getTimeSpentMs() { return timeSpentMs; }
}
