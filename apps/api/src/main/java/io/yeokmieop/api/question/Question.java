package io.yeokmieop.api.question;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> options;

    @Column(name = "answer_idx", nullable = false)
    private short answerIdx;

    @Column(columnDefinition = "text")
    private String explanation;

    @Column(nullable = false)
    private short difficulty;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Question() {}

    public boolean isCorrect(int selectedIdx) {
        return selectedIdx == answerIdx;
    }

    public void updateExplanation(String text) {
        if (text != null && !text.isBlank()) this.explanation = text;
    }

    public Long getId() { return id; }
    public Long getCategoryId() { return categoryId; }
    public String getContent() { return content; }
    public List<String> getOptions() { return options; }
    public short getAnswerIdx() { return answerIdx; }
    public String getExplanation() { return explanation; }
    public short getDifficulty() { return difficulty; }
}
