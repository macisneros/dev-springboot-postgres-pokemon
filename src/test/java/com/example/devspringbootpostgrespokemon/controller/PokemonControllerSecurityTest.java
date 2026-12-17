package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.model.MovementModel;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.EvolutionRepository;
import com.example.devspringbootpostgrespokemon.repository.MovementRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonMovementsRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonStatisticsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PokemonControllerSecurityTest {

    private static final String POKEMON_URL = "/pokemon/all";
    private static final String ISSUER = "test-issuer";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PokemonRegisteredRepository pokemonRegisteredRepository;

    @Autowired
    private PokemonStatisticsRepository pokemonStatisticsRepository;

    @Autowired
    private EvolutionRepository evolutionRepository;

    @Autowired
    private PokemonMovementsRepository pokemonMovementsRepository;

    @Autowired
    private MovementRepository movementRepository;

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
        movementRepository.deleteAll();
        pokemonRegisteredRepository.deleteAll();
        pikachu = savePokemon("Pikachu");
        savePokemon("Charmander");
        savePokemon("Bulbasaur");

        for (String move : List.of(
                "Impactrueno", "Ataque Rápido", "Cola Férrea", "Rayo", "Psíquico",
                "M1", "M2", "M3", "M4", "M5", "M6", "M7")) {
            movementRepository.save(MovementModel.builder().name(move).build());
        }
    }

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get(POKEMON_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE));
    }

    @Test
    void userRoleCanListPokemon() throws Exception {
        String token = obtainToken("ash", "ash-test-password");
        RegisteredPokemonModel raichu = savePokemon("Raichu");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\",\"Ataque Rápido\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":35,\"attack\":55,\"defense\":40,\"specialAttack\":50,\"specialDefense\":50,\"velocity\":90}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get(POKEMON_URL).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[?(@.name=='Pikachu')].movements", hasItem(contains("Impactrueno", "Ataque Rápido"))))
                .andExpect(jsonPath("$[?(@.name=='Pikachu')].statistics.health", hasItem(35)))
                .andExpect(jsonPath("$[?(@.name=='Pikachu')].statistics.velocity", hasItem(90)))
                .andExpect(jsonPath("$[?(@.name=='Pikachu')].evolution.currentStage", hasItem(1)))
                .andExpect(jsonPath("$[?(@.name=='Pikachu')].evolution.evolvesTo[0].name", hasItem("Raichu")))
                .andExpect(jsonPath("$[?(@.name=='Raichu')].evolution.currentStage", hasItem(2)))
                .andExpect(jsonPath("$[?(@.name=='Raichu')].evolution.evolvesFrom.name", hasItem("Pikachu")))
                .andExpect(jsonPath("$[?(@.name=='Charmander')].movements", hasItem(empty())))
                .andExpect(jsonPath("$[?(@.name=='Charmander')].statistics", hasItem(nullValue())))
                .andExpect(jsonPath("$[?(@.name=='Charmander')].evolution.currentStage", hasItem(1)));
    }

    @Test
    void getPokemonAllFiltersByPartialNameAndRejectsBlank() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(get(POKEMON_URL)
                        .param("name", "ar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Charmander"))
                .andExpect(jsonPath("$[0].movements", empty()));

        mockMvc.perform(get(POKEMON_URL)
                        .param("name", "   ")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get(POKEMON_URL)
                        .param("name", "")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void getPokemonAllSupportsOptionalPaginationBaseOne() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(get(POKEMON_URL)
                        .param("page", "1")
                        .param("limit", "2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].name").value("Pikachu"))
                .andExpect(jsonPath("$.content[1].name").value("Charmander"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.limit").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get(POKEMON_URL)
                        .param("page", "2")
                        .param("limit", "2")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Bulbasaur"))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.limit").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mockMvc.perform(get(POKEMON_URL)
                        .param("name", "ar")
                        .param("page", "1")
                        .param("limit", "5")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Charmander"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        mockMvc.perform(get(POKEMON_URL)
                        .param("page", "0")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(POKEMON_URL)
                        .param("limit", "0")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(POKEMON_URL)
                        .param("limit", "101")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void userRoleCanGetSpecificPokemonById() throws Exception {
        String token = obtainToken("ash", "ash-test-password");
        RegisteredPokemonModel raichu = savePokemon("Raichu");

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.name").value("Pikachu"))
                .andExpect(jsonPath("$.movements.length()").value(0))
                .andExpect(jsonPath("$.statistics").value(nullValue()))
                .andExpect(jsonPath("$.evolution.currentStage").value(1))
                .andExpect(jsonPath("$.evolution.evolvesFrom").value(nullValue()))
                .andExpect(jsonPath("$.evolution.evolvesTo", empty()));

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/statistics")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"health\":35,\"attack\":55,\"defense\":40,\"specialAttack\":50,\"specialDefense\":50,\"velocity\":90}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/evolution")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"evolvedPokemonId\":" + raichu.getId() + "}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.name").value("Pikachu"))
                .andExpect(jsonPath("$.movements.length()").value(1))
                .andExpect(jsonPath("$.movements[0]").value("Impactrueno"))
                .andExpect(jsonPath("$.statistics.health").value(35))
                .andExpect(jsonPath("$.statistics.attack").value(55))
                .andExpect(jsonPath("$.statistics.defense").value(40))
                .andExpect(jsonPath("$.statistics.specialAttack").value(50))
                .andExpect(jsonPath("$.statistics.specialDefense").value(50))
                .andExpect(jsonPath("$.statistics.velocity").value(90))
                .andExpect(jsonPath("$.evolution.currentStage").value(1))
                .andExpect(jsonPath("$.evolution.evolvesFrom").value(nullValue()))
                .andExpect(jsonPath("$.evolution.evolvesTo.length()").value(1))
                .andExpect(jsonPath("$.evolution.evolvesTo[0].id").value(raichu.getId()))
                .andExpect(jsonPath("$.evolution.evolvesTo[0].name").value("Raichu"));

        mockMvc.perform(get("/pokemon/" + raichu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evolution.currentStage").value(2))
                .andExpect(jsonPath("$.evolution.evolvesFrom.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.evolution.evolvesFrom.name").value("Pikachu"))
                .andExpect(jsonPath("$.evolution.evolvesTo", empty()));
    }

    @Test
    void getNonExistentPokemonReturnsNotFound() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(get("/pokemon/999999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminRoleCanListPokemon() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(get(POKEMON_URL).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void adminRoleCanCreatePokemon() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Squirtle\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Squirtle"));
    }

    @Test
    void createDuplicatePokemonCaseInsensitiveReturnsConflict() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"pikachu\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void createPokemonWithBlankNameReturnsBadRequest() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void userRoleCanCreatePokemon() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Squirtle\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Squirtle"));
    }

    @Test
    void unauthenticatedCannotCreatePokemon() throws Exception {
        mockMvc.perform(post("/pokemon")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Squirtle\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRoleCanDeletePokemon() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(delete("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteNonExistentPokemonReturnsNotFound() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(delete("/pokemon/999999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void userRoleCanDeletePokemon() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(delete("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
    }

    @Test
    void unauthenticatedCannotDeletePokemon() throws Exception {
        mockMvc.perform(delete("/pokemon/" + pikachu.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRoleCanUpdatePokemonById() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(put("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Raichu\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.name").value("Raichu"));
    }

    @Test
    void adminRoleCanUpdatePokemonCasingOnSameId() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(put("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"PIKACHU\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("PIKACHU"));
    }

    @Test
    void updatePokemonToExistingOtherPokemonNameReturnsConflict() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(put("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"charmander\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void updateNonExistentPokemonReturnsNotFound() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(put("/pokemon/999999")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Raichu\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatePokemonWithBlankNameReturnsBadRequest() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(put("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void userRoleCanUpdatePokemon() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(put("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Raichu\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Raichu"));
    }

    @Test
    void unauthenticatedCannotUpdatePokemon() throws Exception {
        mockMvc.perform(put("/pokemon/" + pikachu.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Raichu\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRoleCanAddMovementsSequentiallyById() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\",\"Ataque Rápido\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.name").value("Pikachu"))
                .andExpect(jsonPath("$.movements.length()").value(2))
                .andExpect(jsonPath("$.movements[0]").value("Impactrueno"))
                .andExpect(jsonPath("$.movements[1]").value("Ataque Rápido"));

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Cola Férrea\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(3))
                .andExpect(jsonPath("$.movements[0]").value("Impactrueno"))
                .andExpect(jsonPath("$.movements[1]").value("Ataque Rápido"))
                .andExpect(jsonPath("$.movements[2]").value("Cola Férrea"));
    }

    @Test
    void addMovementsExceedingSixSlotsReturnsConflict() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"M1\",\"M2\",\"M3\",\"M4\",\"M5\",\"M6\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(6))
                .andExpect(jsonPath("$.movements[5]").value("M6"));

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"M7\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void addDuplicateMovementToSamePokemonReturnsConflict() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"impactrueno\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void addMovementsToUnknownPokemonReturnsNotFound() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon/999999/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addEmptyMovementsListReturnsBadRequest() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.movements").exists());
    }

    @Test
    void userRoleCanAddMovements() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(1))
                .andExpect(jsonPath("$.movements[0]").value("Impactrueno"));
    }

    @Test
    void deletingPokemonAlsoDeletesItsMovementsInCascade() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
    }

    @Test
    void assignUnregisteredMovementReturnsNotFound() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Hidrocañón\"]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void putPokemonMovementsReplacesAllExistingMovements() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\",\"Ataque Rápido\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Rayo\",\"Cola Férrea\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.name").value("Pikachu"))
                .andExpect(jsonPath("$.movements", contains("Rayo", "Cola Férrea")));
    }

    @Test
    void putPokemonMovementsWithEmptyArrayReturnsBadRequest() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(put("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.movements").exists());
    }

    @Test
    void deletePokemonMovementsClearsAllMovements() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\",\"Ataque Rápido\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements", empty()));

        mockMvc.perform(delete("/pokemon/999999/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void putPokemonMovementsValidatesLimitsDuplicatesAndExistence() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(put("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"M1\",\"M2\",\"M3\",\"M4\",\"M5\",\"M6\",\"M7\"]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\",\"impactrueno\"]}"))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Desconocido\"]}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/pokemon/999999/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\"]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchPokemonMovementSlotsModifiesOnlySpecifiedSlotsAndSupportsSwapAndEmptyNoOp() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\",\"Ataque Rápido\",\"Cola Férrea\"]}"))
                .andExpect(status().isOk());

        // Empty array makes no changes
        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements", contains("Impactrueno", "Ataque Rápido", "Cola Férrea")));

        // Patch slots 1 and 3 while leaving slot 2 untouched
        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":1,\"name\":\"Rayo\"},{\"slot\":3,\"name\":\"Psíquico\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.movements", contains("Rayo", "Ataque Rápido", "Psíquico")));

        // Swap slots 1 and 2 in a single patch
        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":1,\"name\":\"Ataque Rápido\"},{\"slot\":2,\"name\":\"Rayo\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements", contains("Ataque Rápido", "Rayo", "Psíquico")));
    }

    @Test
    void patchPokemonMovementSlotsValidatesSlotRangeDuplicatesAndExistence() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[\"Impactrueno\",\"Ataque Rápido\"]}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":0,\"name\":\"Rayo\"}]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":7,\"name\":\"Rayo\"}]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":1,\"name\":\"Rayo\"},{\"slot\":1,\"name\":\"Cola Férrea\"}]}"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":1,\"name\":\"Ataque Rápido\"}]}"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/pokemon/" + pikachu.getId() + "/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":1,\"name\":\"Inexistente\"}]}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/pokemon/999999/movements")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"movements\":[{\"slot\":1,\"name\":\"Rayo\"}]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void tokenWithoutRequiredRoleIsForbidden() throws Exception {
        String token = encode(Instant.now().plus(5, ChronoUnit.MINUTES), List.of("GUEST"), ISSUER);

        mockMvc.perform(get(POKEMON_URL).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void expiredTokenIsUnauthorized() throws Exception {
        String token = encode(Instant.now().minus(5, ChronoUnit.MINUTES), List.of("USER"), ISSUER);

        mockMvc.perform(get(POKEMON_URL).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFromAnotherIssuerIsUnauthorized() throws Exception {
        String token = encode(Instant.now().plus(5, ChronoUnit.MINUTES), List.of("USER"), "evil-issuer");

        mockMvc.perform(get(POKEMON_URL).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIsUnauthorized() throws Exception {
        byte[] foreignSecret = "another-secret-key-with-at-least-32-chars".getBytes(StandardCharsets.UTF_8);
        JwtEncoder foreignEncoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(new SecretKeySpec(foreignSecret, "HmacSHA256")));
        String token = encode(foreignEncoder, Instant.now().plus(5, ChronoUnit.MINUTES), List.of("USER"), ISSUER);

        mockMvc.perform(get(POKEMON_URL).header(HttpHeaders.AUTHORIZATION, bearer(token)))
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

    private String encode(Instant expiresAt, List<String> roles, String issuer) {
        return encode(jwtEncoder, expiresAt, roles, issuer);
    }

    private static String encode(JwtEncoder encoder, Instant expiresAt, List<String> roles, String issuer) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("test-user")
                .issuedAt(expiresAt.minus(1, ChronoUnit.HOURS))
                .expiresAt(expiresAt)
                .claim("roles", roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private RegisteredPokemonModel savePokemon(String name) {
        return pokemonRegisteredRepository.save(
                RegisteredPokemonModel.builder()
                        .name(name)
                        .build()
        );
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }
}
