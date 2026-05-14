package com.oyko.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oyko.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String uniqueEmail() {
        return "test-" + UUID.randomUUID().toString().substring(0, 8) + "@oyko.space";
    }

    private String registerAndLogin(String email) throws Exception {
        var registerBody = Map.of(
            "email", email,
            "password", "Password123",
            "prenom", "Antoine",
            "nom", "Moulin"
        );
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerBody)))
            .andExpect(status().isCreated());

        verifyUserEmail(email);

        var loginBody = Map.of("email", email, "password", "Password123");
        var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginBody)))
            .andExpect(status().isOk())
            .andReturn();

        var loginResponse = objectMapper.readValue(loginResult.getResponse().getContentAsString(), Map.class);
        return (String) loginResponse.get("accessToken");
    }

    @Test
    void shouldCompleteFullAuthFlow() throws Exception {
        String email = uniqueEmail();
        var registerBody = Map.of("email", email, "password", "Password123", "prenom", "Antoine", "nom", "Moulin");
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerBody)))
            .andExpect(status().isCreated());

        verifyUserEmail(email);

        var loginBody = Map.of("email", email, "password", "Password123");
        var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andReturn();

        var loginResponse = objectMapper.readValue(loginResult.getResponse().getContentAsString(), Map.class);
        String accessToken = (String) loginResponse.get("accessToken");
        String refreshToken = (String) loginResponse.get("refreshToken");

        mockMvc.perform(get("/api/v1/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email));

        var refreshBody = Map.of("refreshToken", refreshToken);
        var refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshBody)))
            .andExpect(status().isOk())
            .andReturn();

        var refreshResponse = objectMapper.readValue(refreshResult.getResponse().getContentAsString(), Map.class);
        String newRefreshToken = (String) refreshResponse.get("refreshToken");

        mockMvc.perform(post("/api/v1/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", newRefreshToken))))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn403_whenEmailNotVerified() throws Exception {
        String email = uniqueEmail();
        var body = Map.of("email", email, "password", "Password123", "prenom", "A", "nom", "B");
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated());

        var loginBody = Map.of("email", email, "password", "Password123");
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginBody)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
    }

    @Test
    void shouldReturn409_whenEmailAlreadyTaken() throws Exception {
        String email = uniqueEmail();
        var body = Map.of("email", email, "password", "Password123", "prenom", "A", "nom", "B");
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isConflict());
    }

    @Test
    void shouldReturn401_whenPasswordIncorrect() throws Exception {
        String email = uniqueEmail();
        var body = Map.of("email", email, "password", "Password123", "prenom", "A", "nom", "B");
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated());

        verifyUserEmail(email);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "Wrong"))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturn401_whenNoToken() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldUpdateProfile() throws Exception {
        String email = uniqueEmail();
        String accessToken = registerAndLogin(email);

        var profileBody = Map.of("revenusMensuels", 4200.00, "objectifEpargne", 500.00, "modeGestion", "complet");
        mockMvc.perform(put("/api/v1/profile")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(profileBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modeGestion").value("complet"))
            .andExpect(jsonPath("$.revenusMensuels").value(4200.00));
    }
}
