package com.noidafibre.telecom.controller;

import com.noidafibre.telecom.dto.AuthDto;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Arrays;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "refresh_token";

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthDto.TokenResponse> register(
            @Valid @RequestBody AuthDto.RegisterRequest req,
            HttpServletResponse response) {
        AuthDto.TokenResponse tokens = authService.register(req);
        addRefreshCookie(response, tokens.refreshToken());
        return ResponseEntity.status(HttpStatus.CREATED).body(tokens);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDto.TokenResponse> login(
            @Valid @RequestBody AuthDto.LoginRequest req,
            HttpServletResponse response) {
        AuthDto.TokenResponse tokens = authService.login(req);
        addRefreshCookie(response, tokens.refreshToken());
        return ResponseEntity.ok(tokens);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthDto.TokenResponse> refresh(
            @RequestBody(required = false) AuthDto.RefreshRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {
        String token = extractRefreshToken(body, request);
        AuthDto.TokenResponse tokens = authService.refresh(token);
        addRefreshCookie(response, tokens.refreshToken());
        return ResponseEntity.ok(tokens);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestBody(required = false) AuthDto.RefreshRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {
        String token = extractRefreshToken(body, request);
        authService.logout(principal != null ? principal.getUserId() : null, token);
        clearRefreshCookie(response);
    }

    @GetMapping("/me")
    public AuthDto.UserProfile me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return authService.me(principal);
    }

    private static String extractRefreshToken(AuthDto.RefreshRequest body, HttpServletRequest request) {
        if (body != null && body.refreshToken() != null && !body.refreshToken().isBlank()) {
            return body.refreshToken();
        }
        if (request.getCookies() != null) {
            return Arrays.stream(request.getCookies())
                    .filter(c -> REFRESH_COOKIE_NAME.equals(c.getName()))
                    .map(Cookie::getValue)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private static void addRefreshCookie(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(false) // Set true behind HTTPS in production
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(7))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private static void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
