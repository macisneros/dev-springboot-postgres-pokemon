package com.example.devspringbootpostgrespokemon.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void openApiSpecIsPublicAndDocumentsOrderedTagsAndEndpoints() throws Exception {
        String body = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Pokemon Registry API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.tags[*].name", contains(
                        "Auth", "Pokemon", "Pokemon Movements", "Pokemon Evolution", "Pokemon Statistics", "Movements")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/movements'].post.tags", contains("Pokemon Movements")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/movements'].put.tags", contains("Pokemon Movements")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/movements'].patch.tags", contains("Pokemon Movements")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/movements'].delete.tags", contains("Pokemon Movements")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/evolution'].get.tags", contains("Pokemon Evolution")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/evolution'].post.tags", contains("Pokemon Evolution")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/evolution'].put.tags", contains("Pokemon Evolution")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/evolution'].delete.tags", contains("Pokemon Evolution")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/statistics'].get.tags", contains("Pokemon Statistics")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/statistics'].post.tags", contains("Pokemon Statistics")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/statistics'].put.tags", contains("Pokemon Statistics")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/statistics'].patch.tags", contains("Pokemon Statistics")))
                .andExpect(jsonPath("$.paths['/pokemon/{id}/statistics'].delete.tags", contains("Pokemon Statistics")))
                .andExpect(jsonPath("$.paths['/pokemon/all'].get.tags", contains("Pokemon")))
                .andExpect(jsonPath("$.paths['/movements'].get.tags", contains("Movements")))
                .andReturn().getResponse().getContentAsString();

        JsonNode pathsNode = objectMapper.readTree(body).get("paths");
        List<String> actualPathOrder = new ArrayList<>();
        pathsNode.fieldNames().forEachRemaining(actualPathOrder::add);

        assertEquals(List.of(
                "/auth/login",
                "/pokemon/all",
                "/pokemon",
                "/pokemon/{id}",
                "/pokemon/{id}/movements",
                "/pokemon/{id}/evolution",
                "/pokemon/{id}/statistics",
                "/movements",
                "/movements/{id}"
        ), actualPathOrder);
    }

    @Test
    void swaggerUiIsPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
