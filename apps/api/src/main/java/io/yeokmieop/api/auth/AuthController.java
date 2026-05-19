package io.yeokmieop.api.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.yeokmieop.api.auth.AuthDtos.AuthResponse;
import io.yeokmieop.api.auth.AuthDtos.LoginRequest;
import io.yeokmieop.api.auth.AuthDtos.LogoutRequest;
import io.yeokmieop.api.auth.AuthDtos.RefreshRequest;
import io.yeokmieop.api.auth.AuthDtos.SignupRequest;
import io.yeokmieop.api.auth.AuthDtos.TokenPair;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "회원가입/로그인/토큰 재발급")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/signup")
    @Operation(summary = "회원가입")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.signup(req));
    }

    @PostMapping("/login")
    @Operation(summary = "로그인")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return service.login(req);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Access token 재발급")
    public TokenPair refresh(@Valid @RequestBody RefreshRequest req) {
        return service.refresh(req.refreshToken());
    }

    @PostMapping("/logout")
    @Operation(summary = "로그아웃(refresh 토큰 폐기)")
    @ApiResponse(responseCode = "200", description = "로그아웃 성공(멱등 — 이미 폐기된 토큰도 200)")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest req) {
        service.logout(req.refreshToken());
        return ResponseEntity.ok().build();
    }
}
