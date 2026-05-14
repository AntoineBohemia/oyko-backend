package com.oyko.patrimony;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LiabilityResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "liab-" + unique + "@oyko.space",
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
    void shouldCrudLiabilityFull() throws Exception {
        var createBody = Map.of(
            "nom", "Prêt immobilier",
            "type", "immobilier",
            "preteur", "BNP Paribas",
            "capitalInitial", 200000.00,
            "capitalRestant", 150000.00,
            "tauxInteret", 3.25,
            "mensualite", 1200.00,
            "jourPrelevement", 5
        );
        var createResult = mockMvc.perform(post("/api/v1/liabilities")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nom").value("Prêt immobilier"))
            .andExpect(jsonPath("$.type").value("immobilier"))
            .andExpect(jsonPath("$.prochainPrelevement").isNotEmpty())
            .andReturn();

        var created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        String liabId = (String) created.get("id");

        mockMvc.perform(get("/api/v1/liabilities")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dettes.length()").value(1))
            .andExpect(jsonPath("$.totaux.totalCapitalRestant").value(150000.00))
            .andExpect(jsonPath("$.totaux.totalMensualites").value(1200.00));

        mockMvc.perform(delete("/api/v1/liabilities/" + liabId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn400_whenCurrentExceedsInitial() throws Exception {
        var body = Map.of(
            "nom", "Bad Loan",
            "type", "consommation",
            "capitalInitial", 10000.00,
            "capitalRestant", 20000.00
        );
        mockMvc.perform(post("/api/v1/liabilities")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn404_whenLiabilityNotFound() throws Exception {
        String fakeId = java.util.UUID.randomUUID().toString();
        mockMvc.perform(delete("/api/v1/liabilities/" + fakeId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNotFound());
    }
}
