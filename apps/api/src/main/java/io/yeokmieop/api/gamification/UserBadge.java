package io.yeokmieop.api.gamification;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_badges")
@IdClass(UserBadge.PK.class)
public class UserBadge {

    @Id
    @Column(name = "user_id", columnDefinition = "uuid")
    private UUID userId;

    @Id
    @Column(name = "badge_id")
    private Long badgeId;

    @Column(name = "earned_at", nullable = false, updatable = false)
    private Instant earnedAt = Instant.now();

    protected UserBadge() {}

    public UserBadge(UUID userId, Long badgeId) {
        this.userId = userId;
        this.badgeId = badgeId;
    }

    public UUID getUserId() { return userId; }
    public Long getBadgeId() { return badgeId; }
    public Instant getEarnedAt() { return earnedAt; }

    public static class PK implements Serializable {
        private UUID userId;
        private Long badgeId;

        public PK() {}
        public PK(UUID userId, Long badgeId) { this.userId = userId; this.badgeId = badgeId; }

        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PK pk)) return false;
            return Objects.equals(userId, pk.userId) && Objects.equals(badgeId, pk.badgeId);
        }
        @Override public int hashCode() { return Objects.hash(userId, badgeId); }
    }
}
