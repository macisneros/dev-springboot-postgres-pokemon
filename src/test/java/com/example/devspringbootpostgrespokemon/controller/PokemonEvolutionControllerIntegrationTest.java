package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.EvolutionRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonMovementsRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonStatisticsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PokemonEvolutionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PokemonStatisticsRepository pokemonStatisticsRepository;

    @Autowired
    private EvolutionRepository evolutionRepository;

    @Autowired
    private PokemonMovementsRepository pokemonMovementsRepository;

    @Autowired
    private PokemonRegisteredRepository pokemonRegisteredRepository;

    @Autowired
    private CacheManager cacheManager;

    private RegisteredPokemonModel pichu;
    private RegisteredPokemonModel pikachu;
    private RegisteredPokemonModel raichu;

    @BeforeEach
    void setUp() {
        cacheManager.getCacheNames().forEach(name -> {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
        pokemonStatisticsRepository.deleteAll();
        evolutionRepository.deleteAll();
        pokemonMovementsRepository.deleteAll();
        pokemonRegisteredRepository.deleteAll();

        pichu = savePokemon("Pichu");
        pikachu = savePokemon("Pikachu");
        raichu = savePokemon("Raichu");
    }

    @Test
    void createsThreeStageEvolutionChainAndComputesStagesAutomatically() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + pikachu.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pokemon.name").value("Pichu"))
                .andExpect(jsonPath("$.evolvedPokemon.name").value("Pikachu"))
                .andExpect(jsonPath("$.currentStage").value(1))
                .andExpect(jsonPath("$.evolvedStage").value(2));

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pokemon.name").value("Pikachu"))
                .andExpect(jsonPath("$.evolvedPokemon.name").value("Raichu"))
                .andExpect(jsonPath("$.currentStage").value(2))
                .andExpect(jsonPath("$.evolvedStage").value(3));

        mockMvc.perform(get("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(1))
                .andExpect(jsonPath("$.evolvesFrom").value(nullValue()))
                .andExpect(jsonPath("$.evolvesTo[0].name").value("Pikachu"));

        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(2))
                .andExpect(jsonPath("$.evolvesFrom.name").value("Pichu"))
                .andExpect(jsonPath("$.evolvesTo[0].name").value("Raichu"));

        mockMvc.perform(get("/pokemon/" + raichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(3))
                .andExpect(jsonPath("$.evolvesFrom.name").value("Pikachu"))
                .andExpect(jsonPath("$.evolvesTo", empty()));
    }

    @Test
    void insertingPreEvolutionLaterPropagatesStagesToDescendantsAndDeleteRecalculates() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        // First link Pikachu -> Raichu (starts at stage 1 -> 2)
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentStage").value(1));

        // Then link Pichu -> Pikachu (1 -> 2), so Pikachu becomes stage 2 and Raichu stage 3
        mockMvc.perform(post("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + pikachu.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currentStage").value(1));

        mockMvc.perform(get("/pokemon/" + raichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(3));

        // Delete Pichu -> Pikachu; Pikachu drops back to stage 1 and Raichu to stage 2
        mockMvc.perform(delete("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(1))
                .andExpect(jsonPath("$.evolvesFrom").value(nullValue()));

        mockMvc.perform(get("/pokemon/" + raichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(2));
    }

    @Test
    void supportsBranchedEvolutionsAndSelectiveDeleteByEvolvedPokemonId() throws Exception {
        String token = obtainToken("ash", "ash-test-password");
        RegisteredPokemonModel eevee = savePokemon("Eevee");
        RegisteredPokemonModel vaporeon = savePokemon("Vaporeon");
        RegisteredPokemonModel jolteon = savePokemon("Jolteon");

        mockMvc.perform(post("/pokemon/" + eevee.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + vaporeon.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/pokemon/" + eevee.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + jolteon.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/pokemon/" + eevee.getId() + "/evolution")
                        .param("evolvedPokemonId", String.valueOf(vaporeon.getId()))
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/pokemon/" + eevee.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evolvesTo.length()").value(1))
                .andExpect(jsonPath("$.evolvesTo[0].name").value("Jolteon"));
    }

    @Test
    void putEvolutionReplacesExistingEvolutionAndRecalculatesOldAndNewStages() throws Exception {
        String token = obtainToken("ash", "ash-test-password");
        RegisteredPokemonModel alolanPikachu = savePokemon("Alolan Pikachu");

        // Pichu -> Pikachu -> Raichu (stages 1 -> 2 -> 3)
        mockMvc.perform(post("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + pikachu.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isCreated());

        // Replace Pichu's evolution with Alolan Pikachu
        mockMvc.perform(put("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + alolanPikachu.getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pokemon.name").value("Pichu"))
                .andExpect(jsonPath("$.evolvedPokemon.name").value("Alolan Pikachu"))
                .andExpect(jsonPath("$.currentStage").value(1))
                .andExpect(jsonPath("$.evolvedStage").value(2));

        // Detached Pikachu -> Raichu drops back to stages 1 -> 2
        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(1))
                .andExpect(jsonPath("$.evolvesFrom").value(nullValue()));

        mockMvc.perform(get("/pokemon/" + raichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStage").value(2));

        // Conflicts & not found on PUT
        mockMvc.perform(put("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/pokemon/999999/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + pikachu.getId() + "}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesSelfEvolutionCyclesDuplicatesAndNotFound() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        // Self-evolution
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + pikachu.getId() + "}"))
                .andExpect(status().isConflict());

        // Link Pichu -> Pikachu -> Raichu
        mockMvc.perform(post("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + pikachu.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isCreated());

        // Cycle Raichu -> Pichu
        mockMvc.perform(post("/pokemon/" + raichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + pichu.getId() + "}"))
                .andExpect(status().isConflict());

        // Already has a pre-evolution
        mockMvc.perform(post("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isConflict());

        // Missing field -> 400
        mockMvc.perform(post("/pokemon/" + pichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // Unknown pokemon -> 404
        mockMvc.perform(get("/pokemon/999999/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());

        // Delete when no outgoing evolution exists -> 404
        mockMvc.perform(delete("/pokemon/" + raichu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());

        // Unauthenticated -> 401
        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/evolution"))
                .andExpect(status().isUnauthorized());
    }

    private RegisteredPokemonModel savePokemon(String name) {
        return pokemonRegisteredRepository.save(
                RegisteredPokemonModel.builder().name(name).build()
        );
    }

    private String obtainToken(String username, String password) throws Exception {
        String body = String.format("{\"username\":\"%s\",\"password\":\"%s\"}", username, password);
        String response = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
