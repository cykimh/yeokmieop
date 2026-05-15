package io.yeokmieop.api.gamification;

/**
 * 사용자 레벨에서 파생되는 관직 등급. 게임 밸런싱 한 줄로 수정 가능하도록 DB가 아닌 enum으로 보관.
 * 등급 도달 시점은 {@code minLevel}, 다음 등급까지의 폭은 enum 선언 순서로 결정된다.
 */
public enum Rank {
    COMMONER(1, "백성"),
    HYANGNI(6, "향리"),
    HYEONGAM(11, "현감"),
    GUNSU(16, "군수"),
    GWANCHALSA(21, "관찰사"),
    PANSEO(26, "판서"),
    YEONGUIJEONG(31, "영의정");

    private static final Rank[] VALUES = values();

    private final int minLevel;
    private final String displayName;

    Rank(int minLevel, String displayName) {
        this.minLevel = minLevel;
        this.displayName = displayName;
    }

    public int minLevel() { return minLevel; }
    public String displayName() { return displayName; }

    /** 다음 등급. 최고 등급이면 null. */
    public Rank next() {
        int idx = ordinal();
        return (idx + 1 < VALUES.length) ? VALUES[idx + 1] : null;
    }

    /** 다음 등급에 도달하는 최소 레벨. 최고 등급이면 null. */
    public Integer nextRankAtLevel() {
        Rank n = next();
        return n == null ? null : n.minLevel;
    }

    public static Rank forLevel(int level) {
        Rank result = VALUES[0];
        for (Rank r : VALUES) {
            if (level >= r.minLevel) result = r;
            else break;
        }
        return result;
    }
}
