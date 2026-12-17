package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.model.MovementModel;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.EvolutionRepository;
import com.example.devspringbootpostgrespokemon.repository.MovementRepository;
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

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MovementControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MovementRepository movementRepository;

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
        movementRepository.deleteAll();
        pokemonRegisteredRepository.deleteAll();
    }

    @Test
    void userRoleCanCreateAndListMovements() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Impactrueno\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Impactrueno"));

        mockMvc.perform(get("/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Impactrueno"));
    }

    @Test
    void getMovementsFiltersByPartialNameCaseInsensitive() throws Exception {
        String token = obtainToken("ash", "ash-test-password");
        movementRepository.save(MovementModel.builder().name("Impactrueno").build());
        movementRepository.save(MovementModel.builder().name("Trueno").build());
        movementRepository.save(MovementModel.builder().name("Ataque Rápido").build());

        mockMvc.perform(get("/movements")
                        .param("name", "trueno")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].name", containsInAnyOrder("Impactrueno", "Trueno")));

        mockMvc.perform(get("/movements")
                        .param("name", "inexistente")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get("/movements")
                        .param("name", "   ")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/movements")
                        .param("name", "")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createDuplicateMovementCaseInsensitiveReturnsConflict() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Impactrueno\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"impactrueno\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void createMovementWithBlankNameReturnsBadRequest() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void unauthenticatedCannotCreateMovement() throws Exception {
        mockMvc.perform(post("/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Impactrueno\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userRoleCanDeleteMovementById() throws Exception {
        String token = obtainToken("ash", "ash-test-password");
        MovementModel saved = movementRepository.save(MovementModel.builder().name("Impactrueno").build());

        mockMvc.perform(delete("/movements/" + saved.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deletingAssignedMovementClearsPokemonSlotAndDeletesMovement() throws Exception {
        String token = obtainToken("ash", "ash-test-password");
        RegisteredPokemonModel pikachu = pokemonRegisteredRepository.save(
                RegisteredPokemonModel.builder().name("Pikachu").build());
        MovementModel impactrueno = movementRepository.save(
                MovementModel.builder().name("Impactrueno").build());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements[0]").value("Impactrueno"));

        mockMvc.perform(delete("/movements/" + impactrueno.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteNonExistentMovementReturnsNotFound() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(delete("/movements/999999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedCannotDeleteMovement() throws Exception {
        MovementModel saved = movementRepository.save(MovementModel.builder().name("Impactrueno").build());

        mockMvc.perform(delete("/movements/" + saved.getId()))
                .andExpect(status().isUnauthorized());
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
}
