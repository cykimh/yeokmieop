package io.yeokmieop.api.ai;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public final class AiDtos {
    private AiDtos() {}

    public record ExplainRequest(
            @NotNull Long questionId,
            @Min(0) int selectedIdx
    ) {}

    public record ExplainResponse(String explanation, boolean cached) {}

    public record CoachingResponse(String message) {}
}
