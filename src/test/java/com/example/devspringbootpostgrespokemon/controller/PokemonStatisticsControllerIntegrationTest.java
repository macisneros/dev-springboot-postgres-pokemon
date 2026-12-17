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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PokemonStatisticsControllerIntegrationTest {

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

    private RegisteredPokemonModel pikachu;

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

        pikachu = pokemonRegisteredRepository.save(
                RegisteredPokemonModel.builder().name("Pikachu").build());
    }

    @Test
    void fullCrudAndPatchLifecycleForPokemonStatistics() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        // GET before registering stats -> 404
        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());

        // POST creates the 6 stats -> 201
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":35,\"attack\":55,\"defense\":40,\"specialAttack\":50,\"specialDefense\":50,\"velocity\":90}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.name").value("Pikachu"))
                .andExpect(jsonPath("$.health").value(35))
                .andExpect(jsonPath("$.attack").value(55))
                .andExpect(jsonPath("$.defense").value(40))
                .andExpect(jsonPath("$.specialAttack").value(50))
                .andExpect(jsonPath("$.specialDefense").value(50))
                .andExpect(jsonPath("$.velocity").value(90));

        // Duplicate POST -> 409
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":35,\"attack\":55,\"defense\":40,\"specialAttack\":50,\"specialDefense\":50,\"velocity\":90}"))
                .andExpect(status().isConflict());

        // PATCH updates only specified fields
        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"attack\":80,\"velocity\":110}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.health").value(35))
                .andExpect(jsonPath("$.attack").value(80))
                .andExpect(jsonPath("$.defense").value(40))
                .andExpect(jsonPath("$.specialAttack").value(50))
                .andExpect(jsonPath("$.specialDefense").value(50))
                .andExpect(jsonPath("$.velocity").value(110));

        // PUT replaces all 6 stats
        mockMvc.perform(put("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":60,\"attack\":90,\"defense\":55,\"specialAttack\":90,\"specialDefense\":80,\"velocity\":110}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.health").value(60))
                .andExpect(jsonPath("$.specialAttack").value(90));

        // GET verifies persisted state
        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.health").value(60))
                .andExpect(jsonPath("$.velocity").value(110));

        // DELETE -> 204, then GET -> 404
        mockMvc.perform(delete("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void validatesFieldsNotFoundUnauthorizedAndCascadeDelete() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        // Missing fields / invalid values -> 400
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":0,\"attack\":55}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.health").exists())
                .andExpect(jsonPath("$.fieldErrors.velocity").exists());

        // Unknown pokemon -> 404
        mockMvc.perform(post("/pokemon/999999/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":35,\"attack\":55,\"defense\":40,\"specialAttack\":50,\"specialDefense\":50,\"velocity\":90}"))
                .andExpect(status().isNotFound());

        // Unauthenticated -> 401
        mockMvc.perform(get("/pokemon/" + pikachu.getId() + "/statistics"))
                .andExpect(status().isUnauthorized());

        // Cascade delete when deleting the Pokemon
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":35,\"attack\":55,\"defense\":40,\"specialAttack\":50,\"specialDefense\":50,\"velocity\":90}"))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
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
