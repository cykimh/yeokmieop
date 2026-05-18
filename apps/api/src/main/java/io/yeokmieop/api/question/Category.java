package io.yeokmieop.api.question;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    /**
     * 한국사 표준 9단계 시대 코드 (V6 이후). 자유 문자열 — DB CHECK는 두지 않는다.
     * PREHISTORIC_GOJOSEON, THREE_KINGDOMS, NORTH_SOUTH, GORYEO,
     * JOSEON_EARLY, JOSEON_LATE, ENLIGHTENMENT, JAPANESE_OCCUPATION, CONTEMPORARY
     */
    @Column(nullable = false, length = 20)
    private String era;

    @Column(nullable = false, length = 2)
    private String country;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Category() {}

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getEra() { return era; }
    public String getCountry() { return country; }
}
