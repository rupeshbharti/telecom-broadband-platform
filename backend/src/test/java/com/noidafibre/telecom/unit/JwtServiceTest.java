package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.security.AppUserPrincipal;
import com.noidafibre.telecom.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970", 900_000L);
    }

    @Test
    void generatesAndParsesValidTokenWithClaims() {
        AppUserPrincipal principal = new AppUserPrincipal(10L, "user1", "", "USER", 42L, true);
        String token = jwtService.generateAccessToken(principal);

        assertThat(jwtService.isValid(token)).isTrue();
        Claims claims = jwtService.parseAndValidate(token);
        AppUserPrincipal parsed = jwtService.toPrincipal(claims);

        assertThat(parsed.getUserId()).isEqualTo(10L);
        assertThat(parsed.getUsername()).isEqualTo("user1");
        assertThat(parsed.getRole()).isEqualTo("USER");
        assertThat(parsed.getSubscriberId()).isEqualTo(42L);
    }

    @Test
    void rejectsTamperedOrExpiredToken() {
        AppUserPrincipal principal = new AppUserPrincipal(1L, "admin", "", "ADMIN", null, true);
        String token = jwtService.generateAccessToken(principal);

        assertThat(jwtService.isValid(token + "tamper")).isFalse();

        JwtService expiredJwtService = new JwtService("404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970", -1000L);
        String expired = expiredJwtService.generateAccessToken(principal);
        assertThat(jwtService.isValid(expired)).isFalse();
    }
}
