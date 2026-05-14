package io.yeokmieop.api.user;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_stats")
public class UserStat {

    @Id
    @Column(name = "user_id", columnDefinition = "uuid")
    private UUID userId;

    @Column(nullable = false)
    private short str = 10;

    @Column(nullable = false)
    private short intelligence = 10;

    @Column(nullable = false)
    private short vit = 10;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected UserStat() {}

    public UserStat(UUID userId) { this.userId = userId; }

    public void apply(int newStr, int newInt, int newVit) {
        this.str = (short) clamp(newStr);
        this.intelligence = (short) clamp(newInt);
        this.vit = (short) clamp(newVit);
        this.updatedAt = Instant.now();
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    public UUID getUserId() { return userId; }
    public short getStr() { return str; }
    public short getIntelligence() { return intelligence; }
    public short getVit() { return vit; }
    public Instant getUpdatedAt() { return updatedAt; }
}
