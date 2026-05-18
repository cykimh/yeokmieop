package io.yeokmieop.api.ai;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.yeokmieop.api.ai.AiDtos.CoachingResponse;
import io.yeokmieop.api.ai.AiDtos.ExplainRequest;
import io.yeokmieop.api.ai.AiDtos.ExplainResponse;
import io.yeokmieop.api.auth.CurrentUserId;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "AI")
public class AiController {

    private final AiService service;

    public AiController(AiService service) {
        this.service = service;
    }

    @PostMapping("/api/ai/explain")
    @Operation(summary = "오답/정답 해설 생성 (캐싱 + 사용자별 rate limit)")
    public ExplainResponse explain(@Valid @RequestBody ExplainRequest req) {
        return service.explain(CurrentUserId.require(), req);
    }

    @GetMapping("/api/dashboard/coaching")
    @Operation(summary = "오늘의 한 줄 코칭")
    public CoachingResponse coaching() {
        return service.coachFor(CurrentUserId.require());
    }
}
