package io.yeokmieop.api.question;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.question.QuestionDtos.CategoryView;
import io.yeokmieop.api.question.QuestionDtos.QuestionView;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Question")
public class QuestionController {

    private static final int MAX_SIZE = 50;

    private final CategoryRepository categories;
    private final QuestionRepository questions;

    public QuestionController(CategoryRepository categories, QuestionRepository questions) {
        this.categories = categories;
        this.questions = questions;
    }

    @GetMapping("/categories")
    @Operation(summary = "카테고리 목록")
    public List<CategoryView> listCategories() {
        return categories.findAll().stream().map(CategoryView::of).toList();
    }

    @GetMapping("/questions")
    @Operation(summary = "퀴즈용 문항 N개 무작위 추출 (멀티 카테고리 / 랜덤 전체 지원)")
    public List<QuestionView> sample(
            @RequestParam(required = false) List<Long> categoryId,
            @RequestParam(defaultValue = "false") boolean all,
            @RequestParam(required = false) Short difficulty,
            @RequestParam(defaultValue = "10") int size
    ) {
        int bounded = Math.max(1, Math.min(size, MAX_SIZE));

        List<Long> ids;
        if (all) {
            ids = categories.findAll().stream().map(Category::getId).toList();
        } else if (categoryId != null && !categoryId.isEmpty()) {
            ids = categoryId;
        } else {
            throw new DomainException(HttpStatus.BAD_REQUEST, "MISSING_CATEGORY",
                    "categoryId 또는 all=true 가 필요합니다.");
        }

        return questions.sampleAcross(ids, difficulty, Limit.of(bounded))
                .stream().map(QuestionView::of).toList();
    }
}
