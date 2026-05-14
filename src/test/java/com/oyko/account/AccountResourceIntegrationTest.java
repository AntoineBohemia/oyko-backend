package com.oyko.account;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyko.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "account-" + unique + "@oyko.space",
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
    void shouldCrudAccountFull() throws Exception {
        var createBody = Map.of(
            "nom", "Compte courant BNP",
            "banque", "BNP Paribas",
            "type", "courant",
            "solde", 3450.00
        );
        var createResult = mockMvc.perform(post("/api/v1/accounts")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nom").value("Compte courant BNP"))
            .andExpect(jsonPath("$.type").value("courant"))
            .andExpect(jsonPath("$.solde").value(3450.00))
            .andReturn();

        var created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        String accountId = (String) created.get("id");

        mockMvc.perform(get("/api/v1/accounts")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].nom").value("Compte courant BNP"));

        var updateBody = Map.of("solde", 3200.50);
        mockMvc.perform(put("/api/v1/accounts/" + accountId)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.solde").value(3200.50));

        mockMvc.perform(delete("/api/v1/accounts/" + accountId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/accounts")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void shouldReturn404_whenAccountNotFound() throws Exception {
        String fakeId = java.util.UUID.randomUUID().toString();
        mockMvc.perform(put("/api/v1/accounts/" + fakeId)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("nom", "X"))))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn401_whenNoToken() throws Exception {
        mockMvc.perform(get("/api/v1/accounts"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldNotSeeOtherUsersAccounts() throws Exception {
        var createBody = Map.of(
            "nom", "Private Account",
            "banque", "SG",
            "type", "epargne",
            "solde", 10000.00
        );
        mockMvc.perform(post("/api/v1/accounts")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated());

        String unique2 = java.util.UUID.randomUUID().toString().substring(0, 8);
        var reg2 = Map.of("email", "other-" + unique2 + "@oyko.space", "password", "Password123", "prenom", "B", "nom", "B");
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg2)))
            .andExpect(status().isCreated());

        verifyUserEmail(reg2.get("email"));

        var login2 = Map.of("email", reg2.get("email"), "password", "Password123");
        var loginResult2 = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login2)))
            .andReturn();
        var resp2 = objectMapper.readValue(loginResult2.getResponse().getContentAsString(), Map.class);
        String token2 = (String) resp2.get("accessToken");

        mockMvc.perform(get("/api/v1/accounts")
                .header("Authorization", "Bearer " + token2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }
}
