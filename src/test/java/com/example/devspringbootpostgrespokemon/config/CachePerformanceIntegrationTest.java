package com.example.devspringbootpostgrespokemon.config;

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
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CachePerformanceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private PokemonStatisticsRepository pokemonStatisticsRepository;

    @Autowired
    private EvolutionRepository evolutionRepository;

    @Autowired
    private PokemonMovementsRepository pokemonMovementsRepository;

    @Autowired
    private MovementRepository movementRepository;

    @Autowired
    private PokemonRegisteredRepository pokemonRegisteredRepository;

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
        movementRepository.deleteAll();
        pokemonRegisteredRepository.deleteAll();

        pikachu = pokemonRegisteredRepository.save(RegisteredPokemonModel.builder().name("Pikachu").build());
        movementRepository.save(MovementModel.builder().name("Impactrueno").build());
    }

    @Test
    void repeatedReadsHitCaffeineCacheAndMutationsEvictIt() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        CaffeineCache detailCache = (CaffeineCache) cacheManager.getCache(CacheConfig.POKEMON_DETAIL);
        assertNotNull(detailCache);
        long hitsBefore = detailCache.getNativeCache().stats().hitCount();

        // First GET -> cache miss, populates cache
        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(0));

        // Second GET -> cache hit
        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(0));

        long hitsAfterSecondRead = detailCache.getNativeCache().stats().hitCount();
        assertEquals(hitsBefore + 1, hitsAfterSecondRead);

        // Mutating movements evicts pokemonDetail cache -> next GET reflects new data
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(1))
                .andExpect(jsonPath("$.movements[0]").value("Impactrueno"));

        // Mutating statistics also evicts pokemonDetail cache
        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":35,\"attack\":55,\"defense\":40,\"specialAttack\":50,\"specialDefense\":50,\"velocity\":90}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statistics.health").value(35));
    }

    private String obtainToken(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }
}
