package io.yeokmieop.api.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    // findById(UUID jti) 는 JpaRepository에서 제공
}
