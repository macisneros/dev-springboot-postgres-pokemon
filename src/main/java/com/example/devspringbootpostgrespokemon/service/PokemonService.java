package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.dto.PageResponseDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonMovementsDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonRequestDto;
import com.example.devspringbootpostgrespokemon.exception.DuplicatePokemonException;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.PokemonMovementsRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PokemonService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_LIMIT = 10;

    private final PokemonRegisteredRepository pokemonRegisteredRepository;
    private final PokemonMovementsRepository pokemonMovementsRepository;

    @Transactional(readOnly = true)
    public List<PokemonMovementsDto> getRegisteredPokemons(String name) {
        List<RegisteredPokemonModel> pokemons = (name == null)
                ? pokemonRegisteredRepository.findAllByOrderByIdAsc()
                : pokemonRegisteredRepository.findByNameContainingIgnoreCaseOrderByIdAsc(name.trim());

        return attachMovements(pokemons);
    }

    @Transactional(readOnly = true)
    public PageResponseDto<PokemonMovementsDto> getRegisteredPokemonsPaged(String name, Integer page, Integer limit) {
        int effectivePage = (page != null) ? page : DEFAULT_PAGE;
        int effectiveLimit = (limit != null) ? limit : DEFAULT_LIMIT;

        Pageable pageable = PageRequest.of(effectivePage - 1, effectiveLimit, Sort.by("id").ascending());
        Page<RegisteredPokemonModel> pokemonPage = (name == null)
                ? pokemonRegisteredRepository.findAll(pageable)
                : pokemonRegisteredRepository.findByNameContainingIgnoreCase(name.trim(), pageable);

        return PageResponseDto.<PokemonMovementsDto>builder()
                .content(attachMovements(pokemonPage.getContent()))
                .page(effectivePage)
                .limit(effectiveLimit)
                .totalElements(pokemonPage.getTotalElements())
                .totalPages(pokemonPage.getTotalPages())
                .build();
    }

    @Transactional(readOnly = true)
    public PokemonMovementsDto getSpecificRegisteredPokemon(Long id) {
        RegisteredPokemonModel pokemon = pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
        List<String> movements = pokemonMovementsRepository
                .findByIdPokemonIdOrderBySlotAsc(pokemon.getId()).stream()
                .map(pm -> pm.getMovement().getName())
                .collect(Collectors.toList());

        return PokemonMovementsDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .movements(movements)
                .build();
    }

    @Transactional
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
    public void deletePokemon(Long id) {
        RegisteredPokemonModel pokemon = pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
        pokemonRegisteredRepository.delete(pokemon);
    }

    private List<PokemonMovementsDto> attachMovements(List<RegisteredPokemonModel> pokemons) {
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

        return pokemons.stream()
                .map(pokemon -> PokemonMovementsDto.builder()
                        .id(pokemon.getId())
                        .name(pokemon.getName())
                        .movements(movementsByPokemonId.getOrDefault(pokemon.getId(), List.of()))
                        .build())
                .collect(Collectors.toList());
    }

    private PokemonDto toDto(RegisteredPokemonModel pokemon) {
        return PokemonDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .build();
    }
}
