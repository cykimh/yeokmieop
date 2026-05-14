package io.yeokmieop.api.auth;

import io.yeokmieop.api.auth.AuthDtos.AuthResponse;
import io.yeokmieop.api.auth.AuthDtos.LoginRequest;
import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.auth.AuthDtos.TokenPair;
import io.yeokmieop.api.auth.AuthDtos.UserView;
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

    public AuthService(UserRepository users, UserStatRepository stats, StreakRepository streaks,
                       PasswordEncoder encoder, JwtTokenProvider jwt) {
        this.users = users;
        this.stats = stats;
        this.streaks = streaks;
        this.encoder = encoder;
        this.jwt = jwt;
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

    @Transactional(readOnly = true)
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

    @Transactional(readOnly = true)
    public TokenPair refresh(String refreshToken) {
        UUID userId;
        try {
            userId = jwt.parseRefresh(refreshToken);
        } catch (Exception e) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "리프레시 토큰이 유효하지 않습니다.");
        }
        if (!users.existsById(userId)) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "리프레시 토큰이 유효하지 않습니다.");
        }
        return issueTokens(userId);
    }

    private TokenPair issueTokens(UUID userId) {
        return new TokenPair(jwt.issueAccess(userId), jwt.issueRefresh(userId));
    }

    private UserView toView(User u) {
        return new UserView(u.getId(), u.getEmail(), u.getNickname(), u.getLevel(), u.getExp());
    }
}
