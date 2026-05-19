package io.yeokmieop.api.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private static final String CLAIM_TYPE = "typ";
    private static final String CLAIM_JTI  = "jti";
    private static final String TYPE_ACCESS  = "access";
    private static final String TYPE_REFRESH = "refresh";

    /**
     * refresh 발급 결과. token 문자열, jti, expiresAt을 함께 반환해
     * 서비스가 refresh_tokens 테이블에 row를 저장할 수 있도록 한다.
     */
    public record IssuedRefresh(String token, UUID jti, Instant expiresAt) {}

    /**
     * refresh 파싱 결과. userId(subject)와 jti를 함께 반환한다.
     */
    public record RefreshClaims(UUID userId, UUID jti) {}

    private final SecretKey key;
    private final Duration accessTtl;
    private final Duration refreshTtl;

    public JwtTokenProvider(JwtProperties props) {
        if (props.secret() == null || props.secret().length() < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 characters");
        }
        this.key = Keys.hmacShaKeyFor(props.secret().getBytes());
        this.accessTtl = Duration.ofMinutes(props.accessTtlMin());
        this.refreshTtl = Duration.ofDays(props.refreshTtlDay());
    }

    // ── access ──────────────────────────────────────────────────────────────

    public String issueAccess(UUID userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_TYPE, TYPE_ACCESS)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTtl)))
                .signWith(key)
                .compact();
    }

    public UUID parseAccess(String token) {
        Claims claims = parse(token);
        if (!TYPE_ACCESS.equals(claims.get(CLAIM_TYPE))) {
            throw new IllegalArgumentException("Not an access token");
        }
        return UUID.fromString(claims.getSubject());
    }

    // ── refresh (stateful, jti 포함) ────────────────────────────────────────

    /**
     * refresh 토큰 발급. jti(UUID)를 생성해 클레임에 포함하고 IssuedRefresh로 반환.
     * 서비스는 반환된 jti·expiresAt을 refresh_tokens 테이블에 저장해야 한다.
     */
    public IssuedRefresh issueRefreshToken(UUID userId) {
        UUID jti = UUID.randomUUID();
        Instant now = Instant.now();
        Instant exp = now.plus(refreshTtl);
        String token = Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_TYPE, TYPE_REFRESH)
                .claim(CLAIM_JTI, jti.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(key)
                .compact();
        return new IssuedRefresh(token, jti, exp);
    }

    /**
     * refresh 토큰 파싱. typ=refresh 검증 + subject→userId + jti 클레임→UUID.
     * 서명 불량·만료·typ 불일치 시 예외를 던진다(호출자가 INVALID_REFRESH_TOKEN으로 변환).
     */
    public RefreshClaims parseRefreshToken(String token) {
        Claims claims = parse(token);
        if (!TYPE_REFRESH.equals(claims.get(CLAIM_TYPE))) {
            throw new IllegalArgumentException("Not a refresh token");
        }
        UUID userId = UUID.fromString(claims.getSubject());
        String jtiStr = claims.get(CLAIM_JTI, String.class);
        if (jtiStr == null) {
            throw new IllegalArgumentException("Refresh token has no jti claim");
        }
        return new RefreshClaims(userId, UUID.fromString(jtiStr));
    }

    // ── 하위 호환 (JwtTokenProviderTest, JwtAuthenticationFilter) ───────────

    /**
     * @deprecated issueRefreshToken(UUID) 를 사용하라.
     *             AuthService 외부에서 직접 호출하는 코드가 없으면 제거 예정.
     */
    @Deprecated
    public String issueRefresh(UUID userId) {
        return issueRefreshToken(userId).token();
    }

    /**
     * @deprecated parseRefreshToken(String) 을 사용하라.
     */
    @Deprecated
    public UUID parseRefresh(String token) {
        return parseRefreshToken(token).userId();
    }

    // ── private ─────────────────────────────────────────────────────────────

    private Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
