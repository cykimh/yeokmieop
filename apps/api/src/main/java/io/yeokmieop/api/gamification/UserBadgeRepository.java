package io.yeokmieop.api.gamification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserBadgeRepository extends JpaRepository<UserBadge, UserBadge.PK> {
    List<UserBadge> findByUserId(UUID userId);
}
