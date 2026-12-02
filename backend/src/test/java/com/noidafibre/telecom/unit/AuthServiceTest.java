package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.dto.AuthDto;
import com.noidafibre.telecom.entity.AppUser;
import com.noidafibre.telecom.entity.RefreshToken;
import com.noidafibre.telecom.entity.Subscriber;
import com.noidafibre.telecom.entity.TelecomCircle;
import com.noidafibre.telecom.repository.AppUserRepository;
import com.noidafibre.telecom.repository.RefreshTokenRepository;
import com.noidafibre.telecom.repository.SubscriberRepository;
import com.noidafibre.telecom.repository.TelecomCircleRepository;
import com.noidafibre.telecom.security.JwtService;
import com.noidafibre.telecom.service.AuditService;
import com.noidafibre.telecom.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private AppUserRepository userRepository;
    @Mock private SubscriberRepository subscriberRepository;
    @Mock private TelecomCircleRepository circleRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private AuditService auditService;

    private AuthService authService;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        JwtService jwtService = new JwtService("404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970", 900_000L);
        authService = new AuthService(
                userRepository, subscriberRepository, circleRepository,
                refreshTokenRepository, passwordEncoder, authenticationManager, jwtService, auditService);
    }

    @Test
    void registersNewSubscriberWithUserRoleOnly() {
        TelecomCircle upe = TelecomCircle.builder().id(2L).code("UPE").build();
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(subscriberRepository.findByMobileAndDeletedAtIsNull("9876543211")).thenReturn(Optional.empty());
        when(circleRepository.findByCodeIgnoreCase("UPE")).thenReturn(Optional.of(upe));
        when(subscriberRepository.save(any(Subscriber.class))).thenAnswer(inv -> {
            Subscriber s = inv.getArgument(0);
            s.setId(15L);
            return s;
        });
        when(userRepository.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(25L);
            return u;
        });

        AuthDto.TokenResponse res = authService.register(new AuthDto.RegisterRequest(
                "newuser", "StrongPass123", "Test User", "9876543211", "test@example.com", "UPE", null));

        assertThat(res.accessToken()).isNotBlank();
        assertThat(res.refreshToken()).isNotBlank();
        assertThat(res.user().role()).isEqualTo("USER");
        assertThat(res.user().subscriberId()).isEqualTo(15L);
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void rejectsRevokedRefreshToken() {
        AppUser user = AppUser.builder().id(1L).username("user").role("USER").enabled(true).build();
        RefreshToken revoked = RefreshToken.builder()
                .id(1L).user(user).tokenHash("hash")
                .expiresAt(OffsetDateTime.now().plusDays(1))
                .revoked(true)
                .build();

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> authService.refresh("some-raw-token"))
                .isInstanceOf(BadCredentialsException.class);
    }
}
