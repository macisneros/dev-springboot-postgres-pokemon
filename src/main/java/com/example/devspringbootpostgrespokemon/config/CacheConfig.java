package com.example.devspringbootpostgrespokemon.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String POKEMON_DETAIL = "pokemonDetail";
    public static final String POKEMON_LIST = "pokemonList";
    public static final String MOVEMENTS_CATALOG = "movementsCatalog";
    public static final String POKEMON_STATISTICS = "pokemonStatistics";
    public static final String POKEMON_EVOLUTION = "pokemonEvolution";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager(
                POKEMON_DETAIL,
                POKEMON_LIST,
                MOVEMENTS_CATALOG,
                POKEMON_STATISTICS,
                POKEMON_EVOLUTION
        );
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(500)
                .expireAfterWrite(Duration.ofMinutes(5))
                .recordStats());
        return cacheManager;
    }
}
