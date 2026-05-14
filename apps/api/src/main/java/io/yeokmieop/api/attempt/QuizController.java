package io.yeokmieop.api.attempt;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.yeokmieop.api.attempt.QuizDtos.AttemptDetail;
import io.yeokmieop.api.attempt.QuizDtos.CompleteSessionRequest;
import io.yeokmieop.api.attempt.QuizDtos.CompleteSessionResponse;
import io.yeokmieop.api.attempt.QuizDtos.StartSessionRequest;
import io.yeokmieop.api.attempt.QuizDtos.StartSessionResponse;
import io.yeokmieop.api.auth.CurrentUserId;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/quiz/sessions")
@Tag(name = "Quiz")
public class QuizController {

    private final QuizService service;

    public QuizController(QuizService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "퀴즈 세션 시작")
    public StartSessionResponse start(@Valid @RequestBody StartSessionRequest req) {
        return service.start(CurrentUserId.require(), req);
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "퀴즈 세션 결과 일괄 제출")
    public CompleteSessionResponse complete(@PathVariable UUID id,
                                            @Valid @RequestBody CompleteSessionRequest req) {
        return service.complete(CurrentUserId.require(), id, req);
    }

    @GetMapping("/{id}/attempts")
    @Operation(summary = "세션의 풀이별 상세 (결과 페이지용)")
    public List<AttemptDetail> attempts(@PathVariable UUID id) {
        return service.getSessionDetail(CurrentUserId.require(), id);
    }
}
