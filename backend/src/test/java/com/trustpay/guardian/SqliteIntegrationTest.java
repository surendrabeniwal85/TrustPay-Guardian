package com.trustpay.guardian;

import com.jayway.jsonpath.JsonPath;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("local")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SqliteIntegrationTest {

    @DynamicPropertySource
    static void registerSqliteProperties(DynamicPropertyRegistry registry) throws Exception {
        Path dbFile = Path.of("target", "sqlite-it-" + System.nanoTime() + ".db").toAbsolutePath();
        Files.createDirectories(dbFile.getParent());
        registry.add("spring.datasource.url",
                () -> "jdbc:sqlite:" + dbFile + "?journal_mode=WAL&busy_timeout=10000&foreign_keys=on");
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private Flyway flyway;

    @Test
    @DisplayName("SQLite supports Flyway migrations, real user registration, JWT auth, transfers, fraud alerts, and admin queries")
    void sqliteEndToEndPersistenceAndJwtAuth() throws Exception {
        assertThat(flyway.info().applied()).hasSize(6);

        MockMvc mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        // 1. Register Recipient User -> creates user + savings account
        String recipientReg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Recipient Real User",
                                  "email": "recipient.real@example.com",
                                  "phoneNumber": "9876501111",
                                  "password": "DemoUser@123!"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String recipientToken = JsonPath.read(recipientReg, "$.data.accessToken");

        String recipientAccRes = mockMvc.perform(get("/api/v1/accounts")
                        .header("Authorization", "Bearer " + recipientToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String recipientAccountNumber = JsonPath.read(recipientAccRes, "$.data[0].accountNumber");

        // 2. Register Sender User -> creates user + savings account + JWT
        String senderReg = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "DBeaver Demo User",
                                  "email": "dbeaver.user@example.com",
                                  "phoneNumber": "9876501234",
                                  "password": "DemoUser@123!"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("dbeaver.user@example.com"))
                .andReturn().getResponse().getContentAsString();
        String userToken = JsonPath.read(senderReg, "$.data.accessToken");

        // 3. Fetch created account and deposit funds
        String accRes = mockMvc.perform(get("/api/v1/accounts")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].accountNumber").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        Number accountId = JsonPath.read(accRes, "$.data[0].id");

        mockMvc.perform(post("/api/v1/transactions/deposit")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destinationAccountId\":" + accountId + ",\"amount\":50000.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED_SIMULATED"));

        // 4. Add recipient as beneficiary & send >= 50,000 -> triggers R1 (30) + R4 (30) = 60 -> PENDING_REVIEW
        mockMvc.perform(post("/api/v1/beneficiaries")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientAccountNumber\":\"" + recipientAccountNumber + "\",\"nickname\":\"Real Recipient\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .header("Authorization", "Bearer " + userToken)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceAccountId\":" + accountId + ",\"destinationAccountNumber\":\"" + recipientAccountNumber + "\",\"amount\":55000.00,\"description\":\"SQLite fraud check\"}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.status").value("PENDING_REVIEW"));

        // 5. Login as Admin -> verify registered user appears in User Governance & dashboard metrics load
        String adminLoginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@trustpay.internal\",\"password\":\"DemoSeedPassword123!\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String adminToken = JsonPath.read(adminLoginRes, "$.data.accessToken");

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("search", "dbeaver.user@example.com")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].email").value("dbeaver.user@example.com"));

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.openAlerts").value(1));
    }
}
