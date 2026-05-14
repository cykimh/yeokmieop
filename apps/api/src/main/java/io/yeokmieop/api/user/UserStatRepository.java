package io.yeokmieop.api.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserStatRepository extends JpaRepository<UserStat, UUID> {
}
