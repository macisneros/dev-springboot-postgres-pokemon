package com.example.devspringbootpostgrespokemon.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomiser;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";
    public static final String TAG_AUTH = "Auth";
    public static final String TAG_POKEMON = "Pokemon";
    public static final String TAG_POKEMON_MOVEMENTS = "Pokemon Movements";
    public static final String TAG_POKEMON_EVOLUTION = "Pokemon Evolution";
    public static final String TAG_POKEMON_STATISTICS = "Pokemon Statistics";
    public static final String TAG_MOVEMENTS = "Movements";

    private static final List<String> PATH_ORDER = List.of(
            "/auth/login",
            "/pokemon/all",
            "/pokemon",
            "/pokemon/{id}",
            "/pokemon/{id}/movements",
            "/pokemon/{id}/evolution",
            "/pokemon/{id}/statistics",
            "/movements",
            "/movements/{id}"
    );

    @Bean
    public OpenAPI pokemonOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Pokemon Registry API")
                        .version("1.0.0")
                        .description("API REST con autenticación JWT para consultar, registrar y gestionar Pokémon, sus movimientos y evoluciones en PostgreSQL."))
                .tags(List.of(
                        new Tag().name(TAG_AUTH).description("Autenticación y emisión de tokens JWT"),
                        new Tag().name(TAG_POKEMON).description("CRUD de Pokémon registrados"),
                        new Tag().name(TAG_POKEMON_MOVEMENTS).description("Asignación y actualización de movimientos por Pokémon (máx. 6 slots)"),
                        new Tag().name(TAG_POKEMON_EVOLUTION).description("Relación evolutiva y fases entre Pokémon registrados"),
                        new Tag().name(TAG_POKEMON_STATISTICS).description("Estadísticas de combate por Pokémon (health, attack, defense, specialAttack, specialDefense, velocity)"),
                        new Tag().name(TAG_MOVEMENTS).description("Catálogo maestro de movimientos Pokémon")
                ))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .name(BEARER_AUTH_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }

    @Bean
    public OpenApiCustomiser sortPathsOpenApiCustomiser() {
        return openApi -> {
            Paths existing = openApi.getPaths();
            if (existing == null || existing.isEmpty()) {
                return;
            }
            Paths ordered = new Paths();
            for (String path : PATH_ORDER) {
                PathItem item = existing.get(path);
                if (item != null) {
                    ordered.addPathItem(path, item);
                }
            }
            for (Map.Entry<String, PathItem> entry : existing.entrySet()) {
                if (!ordered.containsKey(entry.getKey())) {
                    ordered.addPathItem(entry.getKey(), entry.getValue());
                }
            }
            openApi.setPaths(ordered);
        };
    }
}
