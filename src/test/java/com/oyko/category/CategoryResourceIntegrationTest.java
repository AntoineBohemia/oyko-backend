package com.oyko.category;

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

class CategoryResourceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String accessToken;

    @BeforeEach
    void authenticate() throws Exception {
        String unique = java.util.UUID.randomUUID().toString().substring(0, 8);
        var registerBody = Map.of(
            "email", "cat-" + unique + "@oyko.space",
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
    void shouldCrudCategoryFull() throws Exception {
        var createBody = Map.of(
            "nom", "Courses",
            "icone", "shopping-cart",
            "couleur", "#FF6B6B",
            "type", "depense",
            "budgetMensuel", 300.00
        );
        var createResult = mockMvc.perform(post("/api/v1/categories")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nom").value("Courses"))
            .andExpect(jsonPath("$.type").value("depense"))
            .andExpect(jsonPath("$.budgetMensuel").value(300.00))
            .andReturn();

        var created = objectMapper.readValue(createResult.getResponse().getContentAsString(), Map.class);
        String categoryId = (String) created.get("id");

        mockMvc.perform(put("/api/v1/categories/" + categoryId)
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("nom", "Alimentation maison"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nom").value("Alimentation maison"));

        mockMvc.perform(delete("/api/v1/categories/" + categoryId)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldReturn409_whenDuplicateName() throws Exception {
        var body = Map.of("nom", "Unique Cat", "type", "depense");
        mockMvc.perform(post("/api/v1/categories")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/categories")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isConflict());
    }

    @Test
    void shouldListCategoriesWithSystemOnes() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(17)));
    }

    @Test
    void shouldFilterByType() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                .param("type", "revenu")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].type").value("revenu"));
    }

    @Test
    void shouldReturn400_whenBudgetOnIncomeCategory() throws Exception {
        var body = Map.of(
            "nom", "Salaire custom",
            "type", "revenu",
            "budgetMensuel", 5000.00
        );
        mockMvc.perform(post("/api/v1/categories")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isBadRequest());
    }
}
