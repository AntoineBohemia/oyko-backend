package com.oyko.transaction;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyko.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransactionResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;
    private String accountId;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "tx-" + unique + "@oyko.space",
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

        var accountBody = Map.of("nom", "Compte courant", "banque", "BNP", "type", "courant", "solde", 5000.00);
        var accountResult = mockMvc.perform(post("/api/v1/accounts")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(accountBody)))
            .andExpect(status().isCreated())
            .andReturn();

        var accountResponse = objectMapper.readValue(accountResult.getResponse().getContentAsString(), Map.class);
        accountId = (String) accountResponse.get("id");
    }

    @Test
    void shouldCrudTransactionFull() throws Exception {
        var createBody = Map.of(
            "montant", -50.00,
            "compteId", accountId,
            "description", "Courses Carrefour",
            "type", "DEBIT",
            "dateTransaction", "2026-05-14"
        );
        var createResult = mockMvc.perform(post("/api/v1/transactions")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.description").value("Courses Carrefour"))
            .andExpect(jsonPath("$.montant").value(-50.00))
            .andExpect(jsonPath("$.type").value("depense"))
            .andReturn();

        var created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        String txId = (String) created.get("id");

        mockMvc.perform(get("/api/v1/transactions")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.transactions.length()").value(1))
            .andExpect(jsonPath("$.total").value(1));

        mockMvc.perform(delete("/api/v1/transactions/" + txId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/transactions")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.transactions.length()").value(0));
    }

    @Test
    void shouldImportTransactions() throws Exception {
        var importBody = Map.of(
            "compteId", accountId,
            "transactions", List.of(
                Map.of("externalId", "ext-1", "montant", -30.00, "dateTransaction", "2026-05-10",
                    "description", "Import 1", "type", "DEBIT"),
                Map.of("externalId", "ext-2", "montant", -45.00, "dateTransaction", "2026-05-11",
                    "description", "Import 2", "type", "DEBIT")
            )
        );
        mockMvc.perform(post("/api/v1/transactions/import")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(importBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.imported").value(2))
            .andExpect(jsonPath("$.skipped").value(0));

        // Import again -> idempotent
        mockMvc.perform(post("/api/v1/transactions/import")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(importBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.imported").value(0))
            .andExpect(jsonPath("$.skipped").value(2));
    }

    @Test
    void shouldBulkDelete() throws Exception {
        var tx1 = Map.of("montant", -10.00, "compteId", accountId, "description", "T1", "type", "DEBIT", "dateTransaction", "2026-05-14");
        var tx2 = Map.of("montant", -20.00, "compteId", accountId, "description", "T2", "type", "DEBIT", "dateTransaction", "2026-05-14");

        var r1 = mockMvc.perform(post("/api/v1/transactions")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tx1)))
            .andExpect(status().isCreated()).andReturn();
        var r2 = mockMvc.perform(post("/api/v1/transactions")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tx2)))
            .andExpect(status().isCreated()).andReturn();

        String id1 = (String) objectMapper.readValue(r1.getResponse().getContentAsString(), Map.class).get("id");
        String id2 = (String) objectMapper.readValue(r2.getResponse().getContentAsString(), Map.class).get("id");

        mockMvc.perform(post("/api/v1/transactions/bulk-delete")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("ids", List.of(id1, id2)))))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/transactions")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.transactions.length()").value(0));
    }

    @Test
    void shouldReturn404_whenTransactionNotFound() throws Exception {
        String fakeId = java.util.UUID.randomUUID().toString();
        mockMvc.perform(delete("/api/v1/transactions/" + fakeId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldFilterByPeriod() throws Exception {
        var body = Map.of("montant", -25.00, "compteId", accountId, "description", "This month",
            "type", "DEBIT", "dateTransaction", "2026-05-14");
        mockMvc.perform(post("/api/v1/transactions")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/transactions")
                .param("period", "this-month")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.transactions.length()").value(1));
    }
}
