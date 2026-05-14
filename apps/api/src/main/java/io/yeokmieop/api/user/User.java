package io.yeokmieop.api.user;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = false, unique = true, length = 40)
    private String nickname;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false)
    private int level = 1;

    @Column(nullable = false)
    private int exp = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected User() {}

    public User(String email, String nickname, String passwordHash) {
        this.email = email;
        this.nickname = nickname;
        this.passwordHash = passwordHash;
    }

    @PreUpdate
    void touch() { this.updatedAt = Instant.now(); }

    public void addExp(int gained, LevelTable levelTable) {
        this.exp += gained;
        while (this.exp >= levelTable.threshold(this.level)) {
            this.exp -= levelTable.threshold(this.level);
            this.level += 1;
        }
        touch();
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getNickname() { return nickname; }
    public String getPasswordHash() { return passwordHash; }
    public int getLevel() { return level; }
    public int getExp() { return exp; }
    public Instant getCreatedAt() { return createdAt; }

    /** 레벨업 임계치 계산 함수 인터페이스 (gamification 모듈에서 주입). */
    @FunctionalInterface
    public interface LevelTable {
        int threshold(int currentLevel);
    }
}
