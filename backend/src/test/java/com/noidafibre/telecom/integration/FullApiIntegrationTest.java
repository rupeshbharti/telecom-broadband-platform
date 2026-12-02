package com.noidafibre.telecom.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noidafibre.telecom.security.RateLimitFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FullApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RateLimitFilter rateLimitFilter;

    private String adminToken;
    private String staffToken;
    private String userToken;

    @BeforeEach
    void setUp() throws Exception {
        rateLimitFilter.clearBuckets();
        adminToken = loginAndGetTokens("admin", "admin123").get("accessToken").asText();
        staffToken = loginAndGetTokens("staff", "staff123").get("accessToken").asText();
        userToken = loginAndGetTokens("user", "user123").get("accessToken").asText();
    }

    private JsonNode loginAndGetTokens(String username, String password) throws Exception {
        String body = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void authRegisterRefreshAndLogoutFlow() throws Exception {
        String regBody = """
                {
                  "username": "intuser99",
                  "password": "Password123",
                  "fullName": "Integration User",
                  "mobile": "9811122233",
                  "email": "int99@example.com",
                  "circleCode": "DEL"
                }
                """;
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(regBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andReturn();

        String refreshToken = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("refreshToken").asText();

        MvcResult refRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String newAccess = objectMapper.readTree(refRes.getResponse().getContentAsString()).get("accessToken").asText();
        String newRefresh = objectMapper.readTree(refRes.getResponse().getContentAsString()).get("refreshToken").asText();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + newAccess)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + newRefresh + "\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void subscriberCrudSearchPlanHistoryAndPlanCrudFlow() throws Exception {
        // Subscriber search, create, update, plan-history, delete
        mockMvc.perform(get("/api/v1/subscribers?q=Rupesh&circle=UPE&status=ACTIVE")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].accountNumber").value("SUB-NOIDA-10001"));

        String createSub = """
                {
                  "accountNumber": "SUB-TEST-9001",
                  "fullName": "Aarav Verma",
                  "mobile": "9822233344",
                  "email": "aarav@example.com",
                  "circleCode": "DEL",
                  "activePlanId": 1
                }
                """;
        MvcResult subRes = mockMvc.perform(post("/api/v1/subscribers")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createSub))
                .andExpect(status().isCreated())
                .andReturn();
        long subId = objectMapper.readTree(subRes.getResponse().getContentAsString()).get("id").asLong();

        String updateSub = """
                {"fullName":"Aarav K Verma","email":"aarav.k@example.com","circleCode":"UPE"}
                """;
        mockMvc.perform(put("/api/v1/subscribers/" + subId)
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateSub))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.circleCode").value("UPE"));

        mockMvc.perform(get("/api/v1/subscribers/1/plan-history")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/subscribers/" + subId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Plan get, create, update, delete
        mockMvc.perform(get("/api/v1/plans/1?circle=UPE")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effectivePrice").value(449.0));

        String createPlan = """
                {
                  "code": "FIBRE-TEST-300M",
                  "name": "Test 300M Plan",
                  "price": 999.00,
                  "validityDays": 30,
                  "dataQuotaGb": 3500.0,
                  "speedMbps": 300,
                  "fupSpeedMbps": 8,
                  "ottBenefits": "Prime"
                }
                """;
        MvcResult planRes = mockMvc.perform(post("/api/v1/plans")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPlan))
                .andExpect(status().isCreated())
                .andReturn();
        long planId = objectMapper.readTree(planRes.getResponse().getContentAsString()).get("id").asLong();

        String updatePlan = """
                {
                  "name": "Test 300M Updated",
                  "price": 949.00,
                  "validityDays": 30,
                  "dataQuotaGb": 3500.0,
                  "speedMbps": 300,
                  "fupSpeedMbps": 8,
                  "ottBenefits": "Prime, Hotstar",
                  "active": true,
                  "version": 0
                }
                """;
        mockMvc.perform(put("/api/v1/plans/" + planId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePlan))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(949.0));

        mockMvc.perform(delete("/api/v1/plans/" + planId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void circlesTowersAndAdminUserManagementFlow() throws Exception {
        // Circle CRUD
        MvcResult cRes = mockMvc.perform(post("/api/v1/circles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"MH\",\"name\":\"Maharashtra\",\"state\":\"Maharashtra\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long circleId = objectMapper.readTree(cRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/circles/" + circleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"MH\",\"name\":\"Maharashtra West\",\"state\":\"Maharashtra\"}"))
                .andExpect(status().isOk());

        // Tower CRUD
        MvcResult tRes = mockMvc.perform(post("/api/v1/towers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"towerCode\":\"PUNE-KP-01\",\"circleCode\":\"MH\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long towerId = objectMapper.readTree(tRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/towers/" + towerId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"towerCode\":\"PUNE-KP-01\",\"circleCode\":\"MH\",\"status\":\"MAINTENANCE\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/towers?circle=MH&status=MAINTENANCE&q=PUNE")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].towerCode").value("PUNE-KP-01"));

        mockMvc.perform(delete("/api/v1/circles/" + circleId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Admin User CRUD
        MvcResult uRes = mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"staff2\",\"password\":\"StaffPass123\",\"role\":\"STAFF\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long userId = objectMapper.readTree(uRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(put("/api/v1/admin/users/" + userId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\",\"enabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        mockMvc.perform(delete("/api/v1/admin/users/" + userId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void rechargeUsageComplaintsAndErrorHandlingFlow() throws Exception {
        // Recharge + list + detail + usage ingestion
        String rechargeJson = """
                {"subscriberId":1,"planId":2,"circleCode":"UPE","simulateFailure":false}
                """;
        MvcResult rRes = mockMvc.perform(post("/api/v1/recharges")
                        .header("Authorization", "Bearer " + userToken)
                        .header("Idempotency-Key", "int-test-idem-2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rechargeJson))
                .andExpect(status().isCreated())
                .andReturn();
        long rechargeId = objectMapper.readTree(rRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/recharges/" + rechargeId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/recharges?subscriberId=1&status=SUCCESS&circle=UPE")
                        .header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/usage?subscriberId=1&towerCode=NOIDA-SEC62-01&dataUsedMb=2500.00&sessionCount=3")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/usage/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSessions").isNumber());

        // Complaints search, me, manual merge, delete
        MvcResult c1 = mockMvc.perform(post("/api/v1/complaints")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subscriberId":1,"towerCode":"NOIDA-SEC62-01","category":"SLOW_SPEED","description":"Slow speed during evening hours","source":"APP"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long parentId = objectMapper.readTree(c1.getResponse().getContentAsString()).get("id").asLong();

        MvcResult c2 = mockMvc.perform(post("/api/v1/complaints")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"subscriberId":1,"towerCode":"NOIDA-SEC62-01","category":"BILLING_DISPUTE","description":"Billing dispute on recent recharge","source":"WEB"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long childId = objectMapper.readTree(c2.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/v1/complaints/me").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/complaints?status=OPEN&q=evening").header("Authorization", "Bearer " + staffToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/complaints/" + childId + "/merge")
                        .header("Authorization", "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentComplaintId\":" + parentId + ",\"note\":\"Duplicate issue\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DUPLICATE"));

        mockMvc.perform(delete("/api/v1/complaints/" + childId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Error handling checks (404, 400 validation)
        mockMvc.perform(get("/api/v1/plans/999999").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("RESOURCE_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/complaints")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subscriberId\":1,\"category\":\"SLOW_SPEED\",\"description\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
    }

    @Test
    void adminCsvImportRejectionsAndBackfillFlow() throws Exception {
        String csv = """
                recordType,accountNumber,planCode,circleCode,amount,paymentRef,towerCode,date,dataUsedMb,category,description,source
                USAGE,SUB-NOIDA-10001,,,,,UNREG-INT-02,2026-11-22,4200.00,,,
                RECHARGE,SUB-NOIDA-10001,FIBRE-100M-30D,DEL,-99.00,PAY-BAD-INT-2,,,,,,
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "seed.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        MvcResult importRes = mockMvc.perform(multipart("/api/v1/admin/imports")
                        .file(file)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.rejectedCount").value(1))
                .andReturn();

        assertThat(importRes.getResponse().getContentAsString()).contains("BATCH-");

        mockMvc.perform(get("/api/v1/admin/imports/rejections")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        mockMvc.perform(get("/api/v1/admin/data-quality/unmatched-towers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/admin/data-quality/unmatched-towers/UNREG-INT-02/map?towerId=1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usageRecordsUpdated").value(1));
    }
}
