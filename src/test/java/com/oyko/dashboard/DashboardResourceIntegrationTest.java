package com.oyko.dashboard;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyko.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DashboardResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "dash-" + unique + "@oyko.space",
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
    void shouldReturnDashboard() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profile").isNotEmpty())
            .andExpect(jsonPath("$.comptes").isArray())
            .andExpect(jsonPath("$.categories").isArray())
            .andExpect(jsonPath("$.chargesFixes").isArray())
            .andExpect(jsonPath("$.transactions").isArray())
            .andExpect(jsonPath("$.patrimoine").isNotEmpty());
    }

    @Test
    void shouldReturnDashboardForEmptyUser() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.patrimoine.valeurNette").value(0));
    }
}
