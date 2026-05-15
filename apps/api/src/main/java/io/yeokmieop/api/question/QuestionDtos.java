package io.yeokmieop.api.question;

import java.util.List;

public final class QuestionDtos {
    private QuestionDtos() {}

    public record CategoryView(Long id, String code, String name, String era, String country) {
        static CategoryView of(Category c) {
            return new CategoryView(c.getId(), c.getCode(), c.getName(), c.getEra(), c.getCountry());
        }
    }

    /** 풀이 화면용 — 정답/해설은 절대 노출하지 않음. */
    public record QuestionView(Long id, Long categoryId, String content, List<String> options, short difficulty) {
        static QuestionView of(Question q) {
            return new QuestionView(q.getId(), q.getCategoryId(), q.getContent(), q.getOptions(), q.getDifficulty());
        }
    }
}
