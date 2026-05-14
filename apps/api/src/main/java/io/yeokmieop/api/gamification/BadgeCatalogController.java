package io.yeokmieop.api.gamification;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/badges")
@Tag(name = "Badge")
public class BadgeCatalogController {

    private final BadgeRepository badges;

    public BadgeCatalogController(BadgeRepository badges) {
        this.badges = badges;
    }

    public record BadgeCatalogView(String code, String name, String icon, String description) {}

    @GetMapping
    @Operation(summary = "전체 뱃지 목록 (획득 여부 무관)")
    public List<BadgeCatalogView> all() {
        return badges.findAll().stream()
                .map(b -> new BadgeCatalogView(b.getCode(), b.getName(), b.getIcon(), b.getDescription()))
                .toList();
    }
}
