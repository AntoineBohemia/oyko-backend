package com.oyko.bank;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyko.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BankResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "bank-" + unique + "@oyko.space",
            "password", "Password123",
            "prenom", "Test",
            "nom", "User"
        );
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerBody)))
            .andExpect(status().isCreated());

        verifyUserEmail(registerBody.get("email"));

        var loginBody = Map.of("email", registerBody.get("email"), "password", "Password123");
        var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginBody)))
            .andExpect(status().isOk())
            .andReturn();

        var loginResponse = objectMapper.readValue(loginResult.getResponse().getContentAsString(), Map.class);
        accessToken = (String) loginResponse.get("accessToken");
    }

    @Test
    void shouldConnectAndSync() throws Exception {
        // Connect
        mockMvc.perform(post("/api/v1/bank/connect")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("callbackUrl", "https://app.oyko.space/callback"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.connectUrl").isNotEmpty())
            .andExpect(jsonPath("$.connectionId").isNotEmpty());

        // Sync
        mockMvc.perform(post("/api/v1/bank/sync")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accountsSynced").value(2))
            .andExpect(jsonPath("$.transactionsImported").value(60))
            .andExpect(jsonPath("$.provider").value("mock"));

        // Sync again -> idempotent
        mockMvc.perform(post("/api/v1/bank/sync")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.transactionsImported").value(0));
    }

    @Test
    void shouldAcceptWebhookWithoutAuth() throws Exception {
        mockMvc.perform(post("/api/v1/bank/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"event\":\"test\"}"))
            .andExpect(status().isBadRequest()); // Invalid signature but not 401
    }
}
