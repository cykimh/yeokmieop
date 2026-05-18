package io.yeokmieop.api.question;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CategoryMigrationTest {

    /** V6 재태깅(100) + V8 시드(시대당 +5, 총 145) 후 기대 분포. HIGH-risk 매핑 가드. */
    private static final Map<String, Long> EXPECTED = Map.of(
            "PREHISTORIC_GOJOSEON", 10L,
            "THREE_KINGDOMS", 15L,
            "NORTH_SOUTH", 14L,
            "GORYEO", 21L,
            "JOSEON_EARLY", 15L,
            "JOSEON_LATE", 28L,
            "ENLIGHTENMENT", 19L,
            "JAPANESE_OCCUPATION", 13L,
            "CONTEMPORARY", 10L
    );

    private static final long TOTAL = 145L;

    @Autowired CategoryRepository categories;
    @Autowired QuestionRepository questions;
    @Autowired JdbcTemplate jdbc;

    @Test
    void v6_replaces_with_nine_standard_eras() {
        List<String> codes = categories.findAll().stream().map(Category::getCode).sorted().toList();
        assertThat(codes).containsExactlyInAnyOrder(
                "KR_PREHISTORIC_GOJOSEON", "KR_THREE_KINGDOMS", "KR_NORTH_SOUTH",
                "KR_GORYEO", "KR_JOSEON_EARLY", "KR_JOSEON_LATE",
                "KR_ENLIGHTENMENT", "KR_JAPANESE_OCCUPATION", "KR_CONTEMPORARY"
        );
        // 구 5 era / KH_* 잔존 없음
        assertThat(codes).noneMatch(c -> c.endsWith("_OLD"));
        assertThat(codes).doesNotContain("KR_ANCIENT", "KR_MEDIEVAL", "KR_EARLY_MODERN",
                "KR_MODERN", "KH_INTRO", "KH_ADV");
    }

    @Test
    void every_category_has_country_kr_and_valid_era() {
        categories.findAll().forEach(c -> {
            assertThat(c.getCountry()).isEqualTo("KR");
            assertThat(c.getEra()).isIn(EXPECTED.keySet().toArray());
        });
    }

    @Test
    void all_questions_remapped_with_exact_per_era_distribution() {
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM questions", Long.class);
        assertThat(total).isEqualTo(TOTAL);

        record EraCount(String era, long count) {}
        List<EraCount> rows = jdbc.query(
                """
                SELECT c.era, COUNT(q.id) AS cnt
                FROM categories c
                LEFT JOIN questions q ON q.category_id = c.id
                GROUP BY c.era
                """,
                (rs, i) -> new EraCount(rs.getString(1), rs.getLong(2))
        );

        Map<String, Long> actual = rows.stream()
                .collect(java.util.stream.Collectors.toMap(EraCount::era, EraCount::count));

        // 9개 시대 정확한 분포 검증 (매핑 오류는 silent → 정확값 단언)
        assertThat(actual).containsExactlyInAnyOrderEntriesOf(EXPECTED);
        assertThat(actual.values().stream().mapToLong(Long::longValue).sum()).isEqualTo(TOTAL);
    }

    @Test
    void unique_era_country_constraint_enforced() {
        Integer count = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM pg_constraint
                WHERE conname = 'uq_categories_era_country'
                """,
                Integer.class
        );
        assertThat(count).isEqualTo(1);
    }

    @Test
    void sample_across_multiple_categories_returns_mixed_eras() {
        List<Category> all = categories.findAll();
        Long goryeo = all.stream().filter(c -> "GORYEO".equals(c.getEra()))
                .findFirst().orElseThrow().getId();
        Long joseonLate = all.stream().filter(c -> "JOSEON_LATE".equals(c.getEra()))
                .findFirst().orElseThrow().getId();

        var picked = questions.sampleAcross(List.of(goryeo, joseonLate), null,
                org.springframework.data.domain.Limit.of(20));
        assertThat(picked).isNotEmpty();
        assertThat(picked).allMatch(q ->
                q.getCategoryId().equals(goryeo) || q.getCategoryId().equals(joseonLate));
    }

    @Test
    void sample_across_all_categories_covers_full_pool() {
        List<Long> allIds = categories.findAll().stream().map(Category::getId).toList();
        var picked = questions.sampleAcross(allIds, null,
                org.springframework.data.domain.Limit.of((int) TOTAL));
        assertThat(picked).hasSize((int) TOTAL);
    }

    @Test
    void questions_sampling_works_per_era_category() {
        EXPECTED.keySet().forEach(era -> {
            Category cat = categories.findAll().stream()
                    .filter(c -> era.equals(c.getEra()))
                    .findFirst().orElseThrow();
            Long n = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM questions WHERE category_id = ?",
                    Long.class, cat.getId()
            );
            assertThat(n).as("era %s should have questions", era).isPositive();
        });
    }
}
