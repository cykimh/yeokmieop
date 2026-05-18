package io.yeokmieop.api.question;

import java.util.List;

public final class QuestionDtos {
    private QuestionDtos() {}

    public record CategoryView(Long id, String code, String name, String era, String country) {
        static CategoryView of(Category c) {
            return new CategoryView(c.getId(), c.getCode(), c.getName(), c.getEra(), c.getCountry());
        }
    }

    /**
     * 풀이 화면용. answerIdx는 즉시 정/오 피드백을 위해 노출한다.
     * (의도된 trade-off: 클라이언트 검증이므로 개발자도구로 정답 확인 가능.
     *  채점·경험치는 서버가 questionId로 재검증하므로 점수 조작은 불가.)
     */
    public record QuestionView(Long id, Long categoryId, String content,
                               List<String> options, short difficulty, short answerIdx) {
        static QuestionView of(Question q) {
            return new QuestionView(q.getId(), q.getCategoryId(), q.getContent(),
                    q.getOptions(), q.getDifficulty(), q.getAnswerIdx());
        }
    }
}
