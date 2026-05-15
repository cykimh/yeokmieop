package io.yeokmieop.api.question;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CategoryMigrationTest {

    @Autowired CategoryRepository categories;
    @Autowired QuestionRepository questions;
    @Autowired JdbcTemplate jdbc;

    @Test
    void v4_replaces_kh_categories_with_kr_era_matrix() {
        List<String> codes = categories.findAll().stream().map(Category::getCode).sorted().toList();
        assertThat(codes).containsExactly(
                "KR_ANCIENT", "KR_CONTEMPORARY", "KR_EARLY_MODERN", "KR_MEDIEVAL", "KR_MODERN"
        );

        // KH_* 코드는 V4 이후 제거되어 있어야 한다
        assertThat(codes).doesNotContain("KH_INTRO", "KH_ADV");
    }

    @Test
    void every_category_has_era_country_kr() {
        categories.findAll().forEach(c -> {
            assertThat(c.getCountry()).isEqualTo("KR");
            assertThat(c.getEra()).isIn("ANCIENT", "MEDIEVAL", "EARLY_MODERN", "MODERN", "CONTEMPORARY");
        });
    }

    @Test
    void all_100_questions_remapped_to_kr_eras_with_expected_distribution() {
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM questions", Long.class);
        assertThat(total).isEqualTo(100L);

        // 시대별 문항 분포 (V4 재태깅 결과)
        record EraCount(String era, long count) {}
        List<EraCount> rows = jdbc.query(
                """
                SELECT c.era, COUNT(q.id) AS cnt
                FROM categories c
                LEFT JOIN questions q ON q.category_id = c.id
                GROUP BY c.era
                ORDER BY c.era
                """,
                (rs, i) -> new EraCount(rs.getString(1), rs.getLong(2))
        );

        assertThat(rows).extracting(EraCount::era).containsExactlyInAnyOrder(
                "ANCIENT", "MEDIEVAL", "EARLY_MODERN", "MODERN", "CONTEMPORARY"
        );
        // 빈 시대 없음
        assertThat(rows).allSatisfy(r -> assertThat(r.count()).isPositive());

        long sum = rows.stream().mapToLong(EraCount::count).sum();
        assertThat(sum).isEqualTo(100L);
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
    void questions_sampling_works_per_era_category() {
        Set<String> codes = Set.of("KR_ANCIENT", "KR_MEDIEVAL", "KR_EARLY_MODERN", "KR_MODERN", "KR_CONTEMPORARY");
        codes.forEach(code -> {
            Category cat = categories.findByCode(code).orElseThrow();
            // 최소 1문항 이상 — 빈 시대 카테고리는 픽커에서 무의미
            Long n = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM questions WHERE category_id = ?",
                    Long.class, cat.getId()
            );
            assertThat(n).as("category %s should have questions", code).isPositive();
        });
    }
}
