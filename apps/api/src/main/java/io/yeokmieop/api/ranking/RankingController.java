package io.yeokmieop.api.ranking;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.yeokmieop.api.auth.CurrentUserId;
import io.yeokmieop.api.ranking.RankingDtos.RankingPage;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ranking")
@Tag(name = "Ranking")
public class RankingController {

    private final RankingService service;

    public RankingController(RankingService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "월별 시즌 랭킹 (누적 level/exp, 해당 월 활동자만)")
    public RankingPage ranking(
            @RequestParam(required = false) String season,
            @RequestParam(defaultValue = "0") int page
    ) {
        return service.page(CurrentUserId.require(), season, page);
    }
}
