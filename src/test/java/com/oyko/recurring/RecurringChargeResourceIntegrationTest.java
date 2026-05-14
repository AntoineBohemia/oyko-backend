package com.oyko.recurring;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RecurringChargeResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "rec-" + unique + "@oyko.space",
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
    void shouldCrudRecurringChargeFull() throws Exception {
        var createBody = Map.of(
            "nom", "Netflix",
            "montant", 15.99,
            "frequence", "mensuel",
            "jourDuMois", 15
        );
        var createResult = mockMvc.perform(post("/api/v1/recurring-charges")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nom").value("Netflix"))
            .andExpect(jsonPath("$.frequence").value("mensuel"))
            .andExpect(jsonPath("$.actif").value(true))
            .andExpect(jsonPath("$.prochainPrelevement").isNotEmpty())
            .andReturn();

        var created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        String chargeId = (String) created.get("id");

        mockMvc.perform(put("/api/v1/recurring-charges/" + chargeId)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("nom", "Netflix Premium"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nom").value("Netflix Premium"));

        mockMvc.perform(delete("/api/v1/recurring-charges/" + chargeId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldToggleCharge() throws Exception {
        var createBody = Map.of("nom", "Spotify", "montant", 9.99, "frequence", "mensuel", "jourDuMois", 1);
        var createResult = mockMvc.perform(post("/api/v1/recurring-charges")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated())
            .andReturn();

        var created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        String chargeId = (String) created.get("id");

        mockMvc.perform(patch("/api/v1/recurring-charges/" + chargeId + "/toggle")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.actif").value(false));

        mockMvc.perform(patch("/api/v1/recurring-charges/" + chargeId + "/toggle")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.actif").value(true));
    }

    @Test
    void shouldReturnListWithAggregations() throws Exception {
        var body1 = Map.of("nom", "Netflix", "montant", 15.99, "frequence", "mensuel", "jourDuMois", 15);
        var body2 = Map.of("nom", "Assurance", "montant", 120.00, "frequence", "trimestriel", "jourDuMois", 5);

        mockMvc.perform(post("/api/v1/recurring-charges")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body1)))
            .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/recurring-charges")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body2)))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/recurring-charges")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.chargesFixes.length()").value(2))
            .andExpect(jsonPath("$.totaux.totalMensuel").isNotEmpty())
            .andExpect(jsonPath("$.totaux.totalAnnuel").isNotEmpty())
            .andExpect(jsonPath("$.timeline").isArray());
    }

    @Test
    void shouldReturn404_whenChargeNotFound() throws Exception {
        String fakeId = java.util.UUID.randomUUID().toString();
        mockMvc.perform(delete("/api/v1/recurring-charges/" + fakeId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNotFound());
    }
}
