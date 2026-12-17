package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.dto.EvolutionDto;
import com.example.devspringbootpostgrespokemon.dto.EvolutionRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonEvolutionResponseDto;
import com.example.devspringbootpostgrespokemon.exception.EvolutionConflictException;
import com.example.devspringbootpostgrespokemon.model.EvolutionModel;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.EvolutionRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PokemonEvolutionService {

    private final PokemonRegisteredRepository pokemonRegisteredRepository;
    private final EvolutionRepository evolutionRepository;

    @Transactional(readOnly = true)
    public PokemonEvolutionResponseDto getEvolutionByPokemonId(Long pokemonId) {
        RegisteredPokemonModel pokemon = findPokemonOrThrow(pokemonId);
        Optional<EvolutionModel> incoming = evolutionRepository.findByEvolvedPokemonId(pokemonId);
        List<EvolutionModel> outgoing = evolutionRepository.findByPokemonIdOrderByIdAsc(pokemonId);

        short currentStage = incoming
                .map(e -> (short) (e.getCurrentStage() + 1))
                .orElse((short) 1);

        PokemonDto evolvesFrom = incoming
                .map(e -> toPokemonDto(e.getPokemon()))
                .orElse(null);

        List<PokemonDto> evolvesTo = outgoing.stream()
                .map(e -> toPokemonDto(e.getEvolvedPokemon()))
                .collect(Collectors.toList());

        return PokemonEvolutionResponseDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .currentStage(currentStage)
                .evolvesFrom(evolvesFrom)
                .evolvesTo(evolvesTo)
                .build();
    }

    @Transactional
    public EvolutionDto createEvolution(Long pokemonId, EvolutionRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonOrThrow(pokemonId);
        RegisteredPokemonModel evolvedPokemon = findPokemonOrThrow(request.getEvolvedPokemonId());

        if (pokemon.getId().equals(evolvedPokemon.getId())) {
            throw new EvolutionConflictException("A Pokemon cannot evolve into itself");
        }

        if (evolutionRepository.existsByEvolvedPokemonId(evolvedPokemon.getId())) {
            throw new EvolutionConflictException(
                    "Pokemon '" + evolvedPokemon.getName() + "' already has a pre-evolution");
        }

        ensureNoCycle(pokemon.getId(), evolvedPokemon.getId());

        short currentStage = evolutionRepository.findByEvolvedPokemonId(pokemon.getId())
                .map(parent -> (short) (parent.getCurrentStage() + 1))
                .orElse((short) 1);

        EvolutionModel saved = evolutionRepository.save(
                EvolutionModel.builder()
                        .pokemon(pokemon)
                        .evolvedPokemon(evolvedPokemon)
                        .currentStage(currentStage)
                        .build()
        );

        propagateStages(evolvedPokemon.getId(), (short) (currentStage + 1));

        return EvolutionDto.builder()
                .id(saved.getId())
                .pokemon(toPokemonDto(pokemon))
                .evolvedPokemon(toPokemonDto(evolvedPokemon))
                .currentStage(saved.getCurrentStage())
                .evolvedStage((short) (saved.getCurrentStage() + 1))
                .build();
    }

    @Transactional
    public EvolutionDto replaceEvolution(Long pokemonId, EvolutionRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonOrThrow(pokemonId);
        RegisteredPokemonModel evolvedPokemon = findPokemonOrThrow(request.getEvolvedPokemonId());

        if (pokemon.getId().equals(evolvedPokemon.getId())) {
            throw new EvolutionConflictException("A Pokemon cannot evolve into itself");
        }

        Optional<EvolutionModel> existingIncoming = evolutionRepository.findByEvolvedPokemonId(evolvedPokemon.getId());
        if (existingIncoming.isPresent()
                && !existingIncoming.get().getPokemon().getId().equals(pokemon.getId())) {
            throw new EvolutionConflictException(
                    "Pokemon '" + evolvedPokemon.getName() + "' already has a pre-evolution");
        }

        ensureNoCycle(pokemon.getId(), evolvedPokemon.getId());

        short currentStage = evolutionRepository.findByEvolvedPokemonId(pokemon.getId())
                .map(parent -> (short) (parent.getCurrentStage() + 1))
                .orElse((short) 1);

        List<EvolutionModel> existingOutgoing = evolutionRepository.findByPokemonIdOrderByIdAsc(pokemon.getId());
        EvolutionModel kept = null;
        List<EvolutionModel> toDelete = new java.util.ArrayList<>();
        List<Long> detachedChildIds = new java.util.ArrayList<>();

        for (EvolutionModel entry : existingOutgoing) {
            if (entry.getEvolvedPokemon().getId().equals(evolvedPokemon.getId())) {
                kept = entry;
            } else {
                toDelete.add(entry);
                detachedChildIds.add(entry.getEvolvedPokemon().getId());
            }
        }

        if (!toDelete.isEmpty()) {
            evolutionRepository.deleteAll(toDelete);
            evolutionRepository.flush();
            for (Long detachedId : detachedChildIds) {
                propagateStages(detachedId, (short) 1);
            }
        }

        EvolutionModel saved;
        if (kept != null) {
            if (kept.getCurrentStage() != currentStage) {
                kept.setCurrentStage(currentStage);
                saved = evolutionRepository.save(kept);
            } else {
                saved = kept;
            }
        } else {
            saved = evolutionRepository.save(
                    EvolutionModel.builder()
                            .pokemon(pokemon)
                            .evolvedPokemon(evolvedPokemon)
                            .currentStage(currentStage)
                            .build()
            );
        }

        propagateStages(evolvedPokemon.getId(), (short) (currentStage + 1));

        return EvolutionDto.builder()
                .id(saved.getId())
                .pokemon(toPokemonDto(pokemon))
                .evolvedPokemon(toPokemonDto(evolvedPokemon))
                .currentStage(saved.getCurrentStage())
                .evolvedStage((short) (saved.getCurrentStage() + 1))
                .build();
    }

    @Transactional
    public void deleteEvolution(Long pokemonId, Long evolvedPokemonId) {
        findPokemonOrThrow(pokemonId);

        if (evolvedPokemonId != null) {
            EvolutionModel evolution = evolutionRepository
                    .findByPokemonIdAndEvolvedPokemonId(pokemonId, evolvedPokemonId)
                    .orElseThrow(() -> new EntityNotFoundException("Evolution not registered"));
            evolutionRepository.delete(evolution);
            propagateStages(evolvedPokemonId, (short) 1);
            return;
        }

        List<EvolutionModel> outgoing = evolutionRepository.findByPokemonIdOrderByIdAsc(pokemonId);
        if (outgoing.isEmpty()) {
            throw new EntityNotFoundException("Evolution not registered");
        }

        List<Long> childIds = outgoing.stream()
                .map(e -> e.getEvolvedPokemon().getId())
                .collect(Collectors.toList());

        evolutionRepository.deleteAll(outgoing);
        for (Long childId : childIds) {
            propagateStages(childId, (short) 1);
        }
    }

    private void ensureNoCycle(Long sourcePokemonId, Long targetEvolvedId) {
        Set<Long> visited = new HashSet<>();
        Long cursor = sourcePokemonId;
        while (cursor != null && visited.add(cursor)) {
            Optional<EvolutionModel> parent = evolutionRepository.findByEvolvedPokemonId(cursor);
            if (parent.isEmpty()) {
                return;
            }
            Long parentId = parent.get().getPokemon().getId();
            if (parentId.equals(targetEvolvedId)) {
                throw new EvolutionConflictException("Evolution cycle detected");
            }
            cursor = parentId;
        }
    }

    private void propagateStages(Long startPokemonId, short startStage) {
        Deque<Long> pokemonQueue = new ArrayDeque<>();
        Deque<Short> stageQueue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();

        pokemonQueue.add(startPokemonId);
        stageQueue.add(startStage);
        visited.add(startPokemonId);

        while (!pokemonQueue.isEmpty()) {
            Long currentId = pokemonQueue.poll();
            short currentStage = stageQueue.poll();

            List<EvolutionModel> children = evolutionRepository.findByPokemonIdOrderByIdAsc(currentId);
            for (EvolutionModel child : children) {
                if (child.getCurrentStage() != currentStage) {
                    child.setCurrentStage(currentStage);
                    evolutionRepository.save(child);
                }
                Long nextPokemonId = child.getEvolvedPokemon().getId();
                if (visited.add(nextPokemonId)) {
                    pokemonQueue.add(nextPokemonId);
                    stageQueue.add((short) (currentStage + 1));
                }
            }
        }
    }

    private RegisteredPokemonModel findPokemonOrThrow(Long id) {
        return pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
    }

    private PokemonDto toPokemonDto(RegisteredPokemonModel pokemon) {
        return PokemonDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .build();
    }
}
