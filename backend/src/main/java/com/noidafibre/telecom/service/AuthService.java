package com.noidafibre.telecom.service;

import com.noidafibre.telecom.dto.AuthDto;
import com.noidafibre.telecom.entity.AppUser;
import com.noidafibre.telecom.entity.RefreshToken;
import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.exception.DuplicateResourceException;
import com.noidafibre.telecom.exception.ResourceNotFoundException;
import com.noidafibre.telecom.repository.AppUserRepository;
import com.noidafibre.telecom.repository.RefreshTokenRepository;
import com.noidafibre.telecom.repository.SubscriberRepository;
import com.noidafibre.telecom.repository.TelecomCircleRepository;
import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AppUserRepository userRepository;
    private final SubscriberRepository subscriberRepository;
    private final TelecomCircleRepository circleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService auditService;

    @Value("${security.jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    @Transactional
    public AuthDto.TokenResponse register(AuthDto.RegisterRequest req) {
        if (userRepository.existsByUsername(req.username().trim())) {
            throw new DuplicateResourceException("Username already taken: " + req.username());
        }

        Subscriber subscriber = resolveOrCreateSubscriber(req);

        AppUser user = AppUser.builder()
                .username(req.username().trim())
                .passwordHash(passwordEncoder.encode(req.password()))
                .role("USER")
                .subscriber(subscriber)
                .enabled(true)
                .build();

        AppUser savedUser = userRepository.save(user);
        auditService.log("APP_USER", savedUser.getId(), "REGISTER", savedUser.getUsername(),
                "Self-registered subscriber account id=" + subscriber.getId());

        return issueTokens(savedUser);
    }

    @Transactional
    public AuthDto.TokenResponse login(AuthDto.LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.username().trim(), req.password()));
        AppUserPrincipal principal = (AppUserPrincipal) auth.getPrincipal();
        AppUser user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        return issueTokens(user);
    }

    @Transactional
    public AuthDto.TokenResponse refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new BadCredentialsException("Refresh token is required");
        }
        String hash = sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        if (Boolean.TRUE.equals(existing.getRevoked()) || existing.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new BadCredentialsException("Refresh token expired or revoked");
        }

        AppUser user = existing.getUser();
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BadCredentialsException("User account is disabled");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return issueTokens(user);
    }

    @Transactional
    public void logout(Long userId, String rawRefreshToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(sha256Hex(rawRefreshToken))
                    .ifPresent(rt -> {
                        rt.setRevoked(true);
                        refreshTokenRepository.save(rt);
                    });
        } else if (userId != null) {
            refreshTokenRepository.revokeAllActiveByUserId(userId);
        }
    }

    @Transactional(readOnly = true)
    public AuthDto.UserProfile me(AppUserPrincipal principal) {
        AppUser user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserProfile(user);
    }

    private Subscriber resolveOrCreateSubscriber(AuthDto.RegisterRequest req) {
        if (req.accountNumber() != null && !req.accountNumber().isBlank()) {
            var existingByAcc = subscriberRepository.findByAccountNumberAndDeletedAtIsNull(req.accountNumber().trim().toUpperCase());
            if (existingByAcc.isPresent()) {
                return existingByAcc.get();
            }
        }
        var existingByMobile = subscriberRepository.findByMobileAndDeletedAtIsNull(req.mobile().trim());
        if (existingByMobile.isPresent()) {
            return existingByMobile.get();
        }

        TelecomCircle circle = circleRepository.findByCodeIgnoreCase(req.circleCode())
                .orElseThrow(() -> new ResourceNotFoundException("Circle not found: " + req.circleCode()));

        String generatedAccount = (req.accountNumber() != null && !req.accountNumber().isBlank())
                ? req.accountNumber().trim().toUpperCase()
                : "SUB-NOIDA-" + (10000 + SECURE_RANDOM.nextInt(90000));

        Subscriber sub = Subscriber.builder()
                .accountNumber(generatedAccount)
                .fullName(req.fullName().trim())
                .mobile(req.mobile().trim())
                .email(req.email())
                .circle(circle)
                .status("ACTIVE")
                .build();
        return subscriberRepository.save(sub);
    }

    private AuthDto.TokenResponse issueTokens(AppUser user) {
        AppUserPrincipal principal = AppUserPrincipal.from(user);
        String accessToken = jwtService.generateAccessToken(principal);

        byte[] randomBytes = new byte[48];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawRefreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        RefreshToken refreshEntity = RefreshToken.builder()
                .user(user)
                .tokenHash(sha256Hex(rawRefreshToken))
                .expiresAt(OffsetDateTime.now().plusNanos(refreshTokenExpirationMs * 1_000_000L))
                .revoked(false)
                .build();
        refreshTokenRepository.save(refreshEntity);

        return new AuthDto.TokenResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds(),
                toUserProfile(user)
        );
    }

    public static AuthDto.UserProfile toUserProfile(AppUser user) {
        return new AuthDto.UserProfile(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.getSubscriber() != null ? user.getSubscriber().getId() : null,
                user.getEnabled(),
                user.getCreatedAt()
        );
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
