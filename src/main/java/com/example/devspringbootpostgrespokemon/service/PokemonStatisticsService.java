package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.config.CacheConfig;
import com.example.devspringbootpostgrespokemon.dto.PatchPokemonStatisticsRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonStatisticsDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonStatisticsRequestDto;
import com.example.devspringbootpostgrespokemon.exception.StatisticsConflictException;
import com.example.devspringbootpostgrespokemon.model.PokemonStatisticsModel;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonStatisticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;

@Service
@RequiredArgsConstructor
public class PokemonStatisticsService {

    private final PokemonRegisteredRepository pokemonRegisteredRepository;
    private final PokemonStatisticsRepository pokemonStatisticsRepository;

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.POKEMON_STATISTICS, key = "#pokemonId")
    public PokemonStatisticsDto getStatistics(Long pokemonId) {
        RegisteredPokemonModel pokemon = findPokemonOrThrow(pokemonId);
        PokemonStatisticsModel stats = findStatisticsOrThrow(pokemon.getId());
        return toDto(pokemon, stats);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.POKEMON_STATISTICS, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_DETAIL, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true)
    })
    public PokemonStatisticsDto createStatistics(Long pokemonId, PokemonStatisticsRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonOrThrow(pokemonId);
        if (pokemonStatisticsRepository.existsById(pokemon.getId())) {
            throw new StatisticsConflictException(
                    "Statistics for Pokemon '" + pokemon.getName() + "' are already registered");
        }

        PokemonStatisticsModel saved = pokemonStatisticsRepository.save(
                PokemonStatisticsModel.builder()
                        .pokemonId(pokemon.getId())
                        .health(request.getHealth())
                        .attack(request.getAttack())
                        .defense(request.getDefense())
                        .specialAttack(request.getSpecialAttack())
                        .specialDefense(request.getSpecialDefense())
                        .velocity(request.getVelocity())
                        .build()
        );

        return toDto(pokemon, saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.POKEMON_STATISTICS, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_DETAIL, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true)
    })
    public PokemonStatisticsDto replaceStatistics(Long pokemonId, PokemonStatisticsRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonOrThrow(pokemonId);
        PokemonStatisticsModel stats = pokemonStatisticsRepository.findById(pokemon.getId())
                .orElseGet(() -> PokemonStatisticsModel.builder()
                        .pokemonId(pokemon.getId())
                        .build());

        stats.setHealth(request.getHealth());
        stats.setAttack(request.getAttack());
        stats.setDefense(request.getDefense());
        stats.setSpecialAttack(request.getSpecialAttack());
        stats.setSpecialDefense(request.getSpecialDefense());
        stats.setVelocity(request.getVelocity());

        PokemonStatisticsModel saved = pokemonStatisticsRepository.save(stats);
        return toDto(pokemon, saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.POKEMON_STATISTICS, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_DETAIL, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true)
    })
    public PokemonStatisticsDto patchStatistics(Long pokemonId, PatchPokemonStatisticsRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonOrThrow(pokemonId);
        PokemonStatisticsModel stats = findStatisticsOrThrow(pokemon.getId());

        if (request.getHealth() != null) {
            stats.setHealth(request.getHealth());
        }
        if (request.getAttack() != null) {
            stats.setAttack(request.getAttack());
        }
        if (request.getDefense() != null) {
            stats.setDefense(request.getDefense());
        }
        if (request.getSpecialAttack() != null) {
            stats.setSpecialAttack(request.getSpecialAttack());
        }
        if (request.getSpecialDefense() != null) {
            stats.setSpecialDefense(request.getSpecialDefense());
        }
        if (request.getVelocity() != null) {
            stats.setVelocity(request.getVelocity());
        }

        PokemonStatisticsModel saved = pokemonStatisticsRepository.save(stats);
        return toDto(pokemon, saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.POKEMON_STATISTICS, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_DETAIL, key = "#pokemonId"),
            @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true)
    })
    public void deleteStatistics(Long pokemonId) {
        findPokemonOrThrow(pokemonId);
        PokemonStatisticsModel stats = findStatisticsOrThrow(pokemonId);
        pokemonStatisticsRepository.delete(stats);
    }

    private RegisteredPokemonModel findPokemonOrThrow(Long id) {
        return pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
    }

    private PokemonStatisticsModel findStatisticsOrThrow(Long pokemonId) {
        return pokemonStatisticsRepository.findById(pokemonId)
                .orElseThrow(() -> new EntityNotFoundException("Statistics not registered for this Pokemon"));
    }

    private PokemonStatisticsDto toDto(RegisteredPokemonModel pokemon, PokemonStatisticsModel stats) {
        return PokemonStatisticsDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .health(stats.getHealth())
                .attack(stats.getAttack())
                .defense(stats.getDefense())
                .specialAttack(stats.getSpecialAttack())
                .specialDefense(stats.getSpecialDefense())
                .velocity(stats.getVelocity())
                .build();
    }
}
