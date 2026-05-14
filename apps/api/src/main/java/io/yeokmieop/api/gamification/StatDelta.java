package io.yeokmieop.api.gamification;

public record StatDelta(int strDelta, int intDelta, int vitDelta) {
    public static final StatDelta ZERO = new StatDelta(0, 0, 0);

    public StatDelta plus(StatDelta other) {
        return new StatDelta(
                this.strDelta + other.strDelta,
                this.intDelta + other.intDelta,
                this.vitDelta + other.vitDelta
        );
    }
}
