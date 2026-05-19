package io.yeokmieop.api.auth;

import io.yeokmieop.api.auth.AuthDtos.AuthResponse;
import io.yeokmieop.api.auth.AuthDtos.LoginRequest;
import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.auth.AuthDtos.TokenPair;
import io.yeokmieop.api.auth.AuthDtos.UserView;
import io.yeokmieop.api.auth.JwtTokenProvider.IssuedRefresh;
import io.yeokmieop.api.auth.JwtTokenProvider.RefreshClaims;
import io.yeokmieop.api.common.exception.DomainException;
import io.yeokmieop.api.user.User;
import io.yeokmieop.api.user.UserRepository;
import io.yeokmieop.api.user.UserStat;
import io.yeokmieop.api.user.UserStatRepository;
import io.yeokmieop.api.user.Streak;
import io.yeokmieop.api.user.StreakRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository users;
    private final UserStatRepository stats;
    private final StreakRepository streaks;
    private final PasswordEncoder encoder;
    private final JwtTokenProvider jwt;
    private final RefreshTokenRepository refreshTokens;

    public AuthService(UserRepository users, UserStatRepository stats, StreakRepository streaks,
                       PasswordEncoder encoder, JwtTokenProvider jwt,
                       RefreshTokenRepository refreshTokens) {
        this.users = users;
        this.stats = stats;
        this.streaks = streaks;
        this.encoder = encoder;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
    }

    @Transactional
    public AuthResponse signup(SignupRequest req) {
        if (users.existsByEmail(req.email())) {
            throw new DomainException(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", "이미 사용 중인 이메일입니다.");
        }
        if (users.existsByNickname(req.nickname())) {
            throw new DomainException(HttpStatus.CONFLICT, "DUPLICATE_NICKNAME", "이미 사용 중인 닉네임입니다.");
        }
        User user = new User(req.email(), req.nickname(), encoder.encode(req.password()));
        users.save(user);
        stats.save(new UserStat(user.getId()));
        streaks.save(new Streak(user.getId()));
        return new AuthResponse(toView(user), issueTokens(user.getId()));
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email())
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "이메일 또는 비밀번호가 올바르지 않습니다."));
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "이메일 또는 비밀번호가 올바르지 않습니다.");
        }
        return new AuthResponse(toView(user), issueTokens(user.getId()));
    }

    /**
     * refresh 토큰 검증 + 회전(rotation).
     * - jti DB 미존재 / revoked / 만료 → 401 INVALID_REFRESH_TOKEN
     * - 유효 → 기존 row revoke + 새 토큰쌍 발급(새 jti row 생성)
     * 옛 refresh를 재사용하면 이미 revokedAt이 set되어 있으므로 401 반환 → 재사용 감지.
     */
    @Transactional
    public TokenPair refresh(String refreshToken) {
        RefreshClaims claims = parseRefreshClaimsOrThrow(refreshToken);

        RefreshToken storedToken = refreshTokens.findById(claims.jti())
                .orElseThrow(this::invalidRefreshEx);

        if (storedToken.isRevoked() || storedToken.isExpired()) {
            throw invalidRefreshEx();
        }

        // 회전: 기존 jti revoke
        storedToken.revoke();
        refreshTokens.save(storedToken);

        // 새 토큰쌍 발급 (새 jti row 저장 포함)
        return issueTokens(storedToken.getUserId());
    }

    /**
     * 로그아웃: refresh 토큰의 jti를 폐기. 멱등.
     * - 파싱 실패(서명 불량·만료·형식 오류) → 조용히 종료 (사용자 열거 방지)
     * - jti row 없어도 정상 (이미 폐기/만료 정리됨으로 간주)
     * - 이미 폐기된 row도 예외 없이 정상 반환
     */
    @Transactional
    public void logout(String refreshToken) {
        RefreshClaims claims;
        try {
            claims = jwt.parseRefreshToken(refreshToken);
        } catch (Exception e) {
            // 유효하지 않은 토큰이라도 logout은 성공으로 처리 (멱등·사용자 열거 방지)
            return;
        }
        refreshTokens.findById(claims.jti()).ifPresent(t -> {
            t.revoke();
            refreshTokens.save(t);
        });
    }

    // ── 내부 헬퍼 ───────────────────────────────────────────────────────────

    /**
     * access + refresh 토큰쌍 발급. refresh jti row를 refresh_tokens에 저장.
     */
    private TokenPair issueTokens(UUID userId) {
        String accessToken = jwt.issueAccess(userId);
        IssuedRefresh issued = jwt.issueRefreshToken(userId);
        refreshTokens.save(new RefreshToken(issued.jti(), userId, issued.expiresAt()));
        return new TokenPair(accessToken, issued.token());
    }

    private RefreshClaims parseRefreshClaimsOrThrow(String token) {
        try {
            return jwt.parseRefreshToken(token);
        } catch (Exception e) {
            throw invalidRefreshEx();
        }
    }

    private DomainException invalidRefreshEx() {
        return new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                "리프레시 토큰이 유효하지 않습니다.");
    }

    private UserView toView(User u) {
        return new UserView(u.getId(), u.getEmail(), u.getNickname(), u.getLevel(), u.getExp());
    }
}
