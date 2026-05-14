package io.yeokmieop.api.auth;

import io.yeokmieop.api.common.exception.DomainException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class CurrentUserId {
    private CurrentUserId() {}

    public static UUID require() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UUID id)) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "인증이 필요합니다.");
        }
        return id;
    }
}
