package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.config.CacheConfig;
import com.example.devspringbootpostgrespokemon.dto.PageResponseDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonDetailDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonRequestDto;
import com.example.devspringbootpostgrespokemon.exception.DuplicatePokemonException;
import com.example.devspringbootpostgrespokemon.model.EvolutionModel;
import com.example.devspringbootpostgrespokemon.model.PokemonStatisticsModel;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.EvolutionRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonMovementsRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonStatisticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PokemonService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_LIMIT = 10;

    private final PokemonRegisteredRepository pokemonRegisteredRepository;
    private final PokemonMovementsRepository pokemonMovementsRepository;
    private final PokemonStatisticsRepository pokemonStatisticsRepository;
    private final EvolutionRepository evolutionRepository;

    @Transactional(readOnly = true)
    @Cacheable(
            value = CacheConfig.POKEMON_LIST,
            key = "'all:' + (#name == null ? '' : #name.trim().toLowerCase())"
    )
    public List<PokemonDetailDto> getRegisteredPokemons(String name) {
        List<RegisteredPokemonModel> pokemons = (name == null)
                ? pokemonRegisteredRepository.findAllByOrderByIdAsc()
                : pokemonRegisteredRepository.findByNameContainingIgnoreCaseOrderByIdAsc(name.trim());

        return buildPokemonDetails(pokemons);
    }

    @Transactional(readOnly = true)
    @Cacheable(
            value = CacheConfig.POKEMON_LIST,
            key = "'paged:' + (#name == null ? '' : #name.trim().toLowerCase()) + ':' + (#page == null ? 1 : #page) + ':' + (#limit == null ? 10 : #limit)"
    )
    public PageResponseDto<PokemonDetailDto> getRegisteredPokemonsPaged(String name, Integer page, Integer limit) {
        int effectivePage = (page != null) ? page : DEFAULT_PAGE;
        int effectiveLimit = (limit != null) ? limit : DEFAULT_LIMIT;

        Pageable pageable = PageRequest.of(effectivePage - 1, effectiveLimit, Sort.by("id").ascending());
        Page<RegisteredPokemonModel> pokemonPage = (name == null)
                ? pokemonRegisteredRepository.findAll(pageable)
                : pokemonRegisteredRepository.findByNameContainingIgnoreCase(name.trim(), pageable);

        return PageResponseDto.<PokemonDetailDto>builder()
                .content(buildPokemonDetails(pokemonPage.getContent()))
                .page(effectivePage)
                .limit(effectiveLimit)
                .totalElements(pokemonPage.getTotalElements())
                .totalPages(pokemonPage.getTotalPages())
                .build();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.POKEMON_DETAIL, key = "#id")
    public PokemonDetailDto getSpecificRegisteredPokemon(Long id) {
        RegisteredPokemonModel pokemon = pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
        return buildPokemonDetails(List.of(pokemon)).get(0);
    }

    @Transactional
    @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true)
    public PokemonDto createPokemon(PokemonRequestDto request) {
        String normalizedName = request.getName().trim();
        if (pokemonRegisteredRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicatePokemonException(
                    "Pokemon '" + normalizedName + "' is already registered");
        }

        RegisteredPokemonModel saved = pokemonRegisteredRepository.save(
                RegisteredPokemonModel.builder()
                        .name(normalizedName)
                        .build()
        );

        return toDto(saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true),
            @CacheEvict(value = CacheConfig.POKEMON_DETAIL, allEntries = true),
            @CacheEvict(value = CacheConfig.POKEMON_STATISTICS, key = "#id"),
            @CacheEvict(value = CacheConfig.POKEMON_EVOLUTION, allEntries = true)
    })
    public PokemonDto updatePokemon(Long id, PokemonRequestDto request) {
        RegisteredPokemonModel pokemon = pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));

        String normalizedName = request.getName().trim();
        if (pokemonRegisteredRepository.existsByNameIgnoreCaseAndIdNot(normalizedName, id)) {
            throw new DuplicatePokemonException(
                    "Pokemon '" + normalizedName + "' is already registered");
        }

        pokemon.setName(normalizedName);
        RegisteredPokemonModel saved = pokemonRegisteredRepository.save(pokemon);
        return toDto(saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true),
            @CacheEvict(value = CacheConfig.POKEMON_DETAIL, allEntries = true),
            @CacheEvict(value = CacheConfig.POKEMON_STATISTICS, key = "#id"),
            @CacheEvict(value = CacheConfig.POKEMON_EVOLUTION, allEntries = true)
    })
    public void deletePokemon(Long id) {
        RegisteredPokemonModel pokemon = pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
        pokemonRegisteredRepository.delete(pokemon);
    }

    private List<PokemonDetailDto> buildPokemonDetails(List<RegisteredPokemonModel> pokemons) {
        if (pokemons.isEmpty()) {
            return List.of();
        }

        List<Long> pokemonIds = pokemons.stream()
                .map(RegisteredPokemonModel::getId)
                .collect(Collectors.toList());

        Map<Long, List<String>> movementsByPokemonId = pokemonMovementsRepository
                .findByIdPokemonIdInOrderByIdPokemonIdAscSlotAsc(pokemonIds).stream()
                .collect(Collectors.groupingBy(
                        pm -> pm.getId().getPokemonId(),
                        Collectors.mapping(pm -> pm.getMovement().getName(), Collectors.toList())));

        Map<Long, PokemonStatisticsModel> statisticsByPokemonId = pokemonStatisticsRepository
                .findAllById(pokemonIds).stream()
                .collect(Collectors.toMap(PokemonStatisticsModel::getPokemonId, Function.identity()));

        Set<Long> pokemonIdSet = new HashSet<>(pokemonIds);
        Map<Long, EvolutionModel> incomingEvolutionByPokemonId = new HashMap<>();
        Map<Long, List<PokemonDto>> outgoingEvolutionsByPokemonId = new HashMap<>();

        for (EvolutionModel evolution : evolutionRepository.findAllRelatedByPokemonIds(pokemonIds)) {
            Long evolvedId = evolution.getEvolvedPokemon().getId();
            if (pokemonIdSet.contains(evolvedId)) {
                incomingEvolutionByPokemonId.putIfAbsent(evolvedId, evolution);
            }
            Long baseId = evolution.getPokemon().getId();
            if (pokemonIdSet.contains(baseId)) {
                outgoingEvolutionsByPokemonId
                        .computeIfAbsent(baseId, k -> new ArrayList<>())
                        .add(toDto(evolution.getEvolvedPokemon()));
            }
        }

        return pokemons.stream()
                .map(pokemon -> {
                    Long id = pokemon.getId();
                    PokemonStatisticsModel stats = statisticsByPokemonId.get(id);
                    EvolutionModel incoming = incomingEvolutionByPokemonId.get(id);
                    short currentStage = (incoming != null)
                            ? (short) (incoming.getCurrentStage() + 1)
                            : 1;
                    PokemonDto evolvesFrom = (incoming != null) ? toDto(incoming.getPokemon()) : null;
                    List<PokemonDto> evolvesTo = outgoingEvolutionsByPokemonId.getOrDefault(id, List.of());

                    return PokemonDetailDto.builder()
                            .id(id)
                            .name(pokemon.getName())
                            .movements(movementsByPokemonId.getOrDefault(id, List.of()))
                            .statistics(toStatisticsSummary(stats))
                            .evolution(PokemonDetailDto.EvolutionSummary.builder()
                                    .currentStage(currentStage)
                                    .evolvesFrom(evolvesFrom)
                                    .evolvesTo(evolvesTo)
                                    .build())
                            .build();
                })
                .collect(Collectors.toList());
    }

    private PokemonDetailDto.StatisticsSummary toStatisticsSummary(PokemonStatisticsModel stats) {
        if (stats == null) {
            return null;
        }
        return PokemonDetailDto.StatisticsSummary.builder()
                .health(stats.getHealth())
                .attack(stats.getAttack())
                .defense(stats.getDefense())
                .specialAttack(stats.getSpecialAttack())
                .specialDefense(stats.getSpecialDefense())
                .velocity(stats.getVelocity())
                .build();
    }

    private PokemonDto toDto(RegisteredPokemonModel pokemon) {
        return PokemonDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .build();
    }
}
