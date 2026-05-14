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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InvestmentResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "inv-" + unique + "@oyko.space",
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
    void shouldCrudInvestmentFull() throws Exception {
        var createBody = Map.of(
            "nom", "Apple Inc",
            "ticker", "AAPL",
            "type", "actions",
            "plateforme", "Degiro",
            "quantite", 10,
            "prixAchatUnitaire", 150.00,
            "prixActuel", 1800.00
        );
        var createResult = mockMvc.perform(post("/api/v1/investments")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nom").value("Apple Inc"))
            .andExpect(jsonPath("$.type").value("actions"))
            .andExpect(jsonPath("$.valeurActuelle").value(1800.00))
            .andReturn();

        var created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        String invId = (String) created.get("id");

        mockMvc.perform(put("/api/v1/investments/" + invId)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("prixActuel", 2000.00))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valeurActuelle").value(2000.00));

        mockMvc.perform(delete("/api/v1/investments/" + invId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturnListWithAggregations() throws Exception {
        var body1 = Map.of("nom", "ETF World", "type", "etf", "prixActuel", 5000.00, "montantAchat", 4000.00);
        var body2 = Map.of("nom", "Bitcoin", "type", "crypto", "prixActuel", 3000.00, "montantAchat", 2000.00);

        mockMvc.perform(post("/api/v1/investments")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body1)))
            .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/investments")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body2)))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/investments")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.investissements.length()").value(2))
            .andExpect(jsonPath("$.totaux.valeurTotale").value(8000.00))
            .andExpect(jsonPath("$.totaux.totalInvesti").value(6000.00))
            .andExpect(jsonPath("$.totaux.plusValueTotale").value(2000.00))
            .andExpect(jsonPath("$.repartitionParType").isArray());
    }

    @Test
    void shouldReturn404_whenInvestmentNotFound() throws Exception {
        String fakeId = java.util.UUID.randomUUID().toString();
        mockMvc.perform(delete("/api/v1/investments/" + fakeId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNotFound());
    }
}
