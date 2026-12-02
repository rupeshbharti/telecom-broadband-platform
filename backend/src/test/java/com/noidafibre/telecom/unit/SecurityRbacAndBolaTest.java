package com.noidafibre.telecom.unit;

import com.noidafibre.telecom.config.SecurityConfig;
import com.noidafibre.telecom.controller.AuthController;
import com.noidafibre.telecom.controller.PlanController;
import com.noidafibre.telecom.controller.SubscriberController;
import com.noidafibre.telecom.dto.AuthDto;
import com.noidafibre.telecom.dto.PlanDto;
import com.noidafibre.telecom.dto.SubscriberDto;
import com.noidafibre.telecom.repository.ComplaintRepository;
import com.noidafibre.telecom.repository.RechargeRepository;
import com.noidafibre.telecom.security.*;
import com.noidafibre.telecom.service.AuthService;
import com.noidafibre.telecom.service.PlanService;
import com.noidafibre.telecom.service.SubscriberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {SubscriberController.class, PlanController.class, AuthController.class})
@Import({
        SecurityConfig.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RateLimitFilter.class,
        RequestIdFilter.class,
        BolaSecurityService.class
})
@TestPropertySource(properties = {
        "security.jwt.secret=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970",
        "rate-limit.public-requests-per-minute=5",
        "rate-limit.auth-requests-per-minute=100"
})
class SecurityRbacAndBolaTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private RateLimitFilter rateLimitFilter;

    @MockBean private SubscriberService subscriberService;
    @MockBean private PlanService planService;
    @MockBean private AuthService authService;
    @MockBean private RechargeRepository rechargeRepository;
    @MockBean private ComplaintRepository complaintRepository;

    private String userToken;
    private String staffToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        rateLimitFilter.clearBuckets();
        userToken = jwtService.generateAccessToken(new AppUserPrincipal(1L, "user", "", "USER", 1L, true));
        staffToken = jwtService.generateAccessToken(new AppUserPrincipal(2L, "staff", "", "STAFF", null, true));
        adminToken = jwtService.generateAccessToken(new AppUserPrincipal(3L, "admin", "", "ADMIN", null, true));
    }

    @Test
    void returns401WithRequestIdWhenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/plans"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.error").value("UNAUTHENTICATED"));
    }

    @Test
    void enforcesRbacForAdminOnlyPlanCreation() throws Exception {
        String body = """
                {
                  "code": "FIBRE-TEST",
                  "name": "Test Plan",
                  "price": 599.00,
                  "validityDays": 30,
                  "dataQuotaGb": 1000,
                  "speedMbps": 100,
                  "fupSpeedMbps": 2
                }
                """;

        // USER cannot create plans -> 403
        mockMvc.perform(post("/api/v1/plans")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCESS_DENIED"));

        // ADMIN can create plans -> 201
        when(planService.createPlan(any(), any())).thenReturn(new PlanDto(
                10L, "FIBRE-TEST", "Test Plan", new BigDecimal("599.00"), new BigDecimal("599.00"),
                30, new BigDecimal("1000"), 100, 2, null, true, 0L, OffsetDateTime.now()));

        mockMvc.perform(post("/api/v1/plans")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("FIBRE-TEST"));
    }

    @Test
    void preventsBolaCrossSubscriberAccess() throws Exception {
        SubscriberDto sub1 = new SubscriberDto(1L, "SUB-1", "User One", "9876543210", "u1@example.com",
                "UPE", "UP East", null, null, "ACTIVE", OffsetDateTime.now());
        SubscriberDto sub2 = new SubscriberDto(2L, "SUB-2", "User Two", "9876543211", "u2@example.com",
                "DEL", "Delhi NCR", null, null, "ACTIVE", OffsetDateTime.now());

        when(subscriberService.getSubscriber(1L)).thenReturn(sub1);
        when(subscriberService.getSubscriber(2L)).thenReturn(sub2);

        // Owner USER (subscriberId=1) can read /subscribers/1 -> 200
        mockMvc.perform(get("/api/v1/subscribers/1")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("SUB-1"));

        // Owner USER (subscriberId=1) cannot read /subscribers/2 -> 403 BOLA blocked
        mockMvc.perform(get("/api/v1/subscribers/2")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCESS_DENIED"));

        // STAFF can read /subscribers/2 -> 200
        mockMvc.perform(get("/api/v1/subscribers/2")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("SUB-2"));
    }

    @Test
    void enforcesRateLimitOnLoginEndpoint() throws Exception {
        String loginJson = """
                {"username":"user","password":"user123"}
                """;
        when(authService.login(any())).thenReturn(new AuthDto.TokenResponse(
                "acc", "ref", "Bearer", 900,
                new AuthDto.UserProfile(1L, "user", "USER", 1L, true, OffsetDateTime.now())));

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson))
                    .andExpect(status().isOk())
                    .andExpect(header().exists("X-RateLimit-Remaining"));
        }

        // 6th request exceeds 5 req/min -> 429
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error").value("RATE_LIMIT_EXCEEDED"));
    }
}
