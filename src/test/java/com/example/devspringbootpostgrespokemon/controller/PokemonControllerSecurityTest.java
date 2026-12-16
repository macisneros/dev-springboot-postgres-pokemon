package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    private RegisteredPokemonModel pikachu;

    @BeforeEach
    void setUp() {
        pokemonRegisteredRepository.deleteAll();
        pikachu = savePokemon("Pikachu");
        savePokemon("Charmander");
        savePokemon("Bulbasaur");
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

        mockMvc.perform(get(POKEMON_URL).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void userRoleCanGetSpecificPokemonById() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pikachu.getId()))
                .andExpect(jsonPath("$.name").value("Pikachu"));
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
    void userRoleCannotCreatePokemon() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(post("/pokemon")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Squirtle\"}"))
                .andExpect(status().isForbidden());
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
    void userRoleCannotDeletePokemon() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(delete("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedCannotDeletePokemon() throws Exception {
        mockMvc.perform(delete("/pokemon/" + pikachu.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRoleCanDeletePokemonByNameCaseInsensitive() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(delete("/pokemon")
                        .param("name", "pikachu")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/pokemon/" + pikachu.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteNonExistentPokemonByNameReturnsNotFound() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(delete("/pokemon")
                        .param("name", "Mewtwo")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletePokemonWithBlankNameReturnsBadRequest() throws Exception {
        String token = obtainToken("admin", "admin-test-password");

        mockMvc.perform(delete("/pokemon")
                        .param("name", "   ")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void userRoleCannotDeletePokemonByName() throws Exception {
        String token = obtainToken("ash", "ash-test-password");

        mockMvc.perform(delete("/pokemon")
                        .param("name", "Pikachu")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedCannotDeletePokemonByName() throws Exception {
        mockMvc.perform(delete("/pokemon").param("name", "Pikachu"))
                .andExpect(status().isUnauthorized());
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
