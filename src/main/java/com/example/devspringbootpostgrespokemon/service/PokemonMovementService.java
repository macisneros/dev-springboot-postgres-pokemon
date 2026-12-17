package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.dto.MovementRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonMovementsDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonMovementsRequestDto;
import com.example.devspringbootpostgrespokemon.exception.MovementConflictException;
import com.example.devspringbootpostgrespokemon.model.MovementModel;
import com.example.devspringbootpostgrespokemon.model.PokemonMovementId;
import com.example.devspringbootpostgrespokemon.model.PokemonMovementsModel;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.MovementRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonMovementsRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PokemonMovementService {

    private static final int MAX_MOVEMENTS = 6;

    private final PokemonRegisteredRepository pokemonRegisteredRepository;
    private final PokemonMovementsRepository pokemonMovementsRepository;
    private final MovementRepository movementRepository;

    @Transactional
    public PokemonMovementsDto addMovementsById(Long id, PokemonMovementsRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonByIdOrThrow(id);
        return appendMovements(pokemon, request.getMovements());
    }

    @Transactional
    public PokemonMovementsDto replaceMovementsById(Long id, PokemonMovementsRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonByIdOrThrow(id);
        List<MovementModel> resolvedMovements = resolveCatalogMovements(request.getMovements());

        Set<Long> seenIds = new HashSet<>();
        for (MovementModel move : resolvedMovements) {
            if (!seenIds.add(move.getId())) {
                throw new MovementConflictException(
                        "Duplicate movement '" + move.getName() + "' in request");
            }
        }

        if (resolvedMovements.size() > MAX_MOVEMENTS) {
            throw new MovementConflictException(
                    "Pokemon '" + pokemon.getName() + "' can have at most " + MAX_MOVEMENTS + " movements");
        }

        pokemonMovementsRepository.deleteByIdPokemonId(pokemon.getId());
        pokemonMovementsRepository.flush();

        List<PokemonMovementsModel> newEntries = new ArrayList<>(resolvedMovements.size());
        for (int i = 0; i < resolvedMovements.size(); i++) {
            MovementModel move = resolvedMovements.get(i);
            newEntries.add(PokemonMovementsModel.builder()
                    .id(PokemonMovementId.builder()
                            .pokemonId(pokemon.getId())
                            .movementId(move.getId())
                            .build())
                    .pokemon(pokemon)
                    .movement(move)
                    .slot((short) (i + 1))
                    .build());
        }

        if (!newEntries.isEmpty()) {
            pokemonMovementsRepository.saveAll(newEntries);
        }

        return toMovementsDto(pokemon, newEntries);
    }

    @Transactional
    public PokemonMovementsDto patchMovementSlotById(Long id, short slot, MovementRequestDto request) {
        RegisteredPokemonModel pokemon = findPokemonByIdOrThrow(id);
        MovementModel newMove = resolveCatalogMovements(List.of(request.getName())).get(0);

        List<PokemonMovementsModel> existing =
                pokemonMovementsRepository.findByIdPokemonIdOrderBySlotAsc(pokemon.getId());

        PokemonMovementsModel existingInSlot = null;
        for (PokemonMovementsModel entry : existing) {
            if (entry.getSlot() == slot) {
                existingInSlot = entry;
            } else if (entry.getId().getMovementId().equals(newMove.getId())) {
                throw new MovementConflictException(
                        "Pokemon '" + pokemon.getName() + "' already has movement '" + newMove.getName() + "'");
            }
        }

        if (existingInSlot != null && existingInSlot.getId().getMovementId().equals(newMove.getId())) {
            return toMovementsDto(pokemon, existing);
        }

        if (existingInSlot != null) {
            pokemonMovementsRepository.delete(existingInSlot);
            pokemonMovementsRepository.flush();
            existing.remove(existingInSlot);
        }

        PokemonMovementsModel replacement = PokemonMovementsModel.builder()
                .id(PokemonMovementId.builder()
                        .pokemonId(pokemon.getId())
                        .movementId(newMove.getId())
                        .build())
                .pokemon(pokemon)
                .movement(newMove)
                .slot(slot)
                .build();

        pokemonMovementsRepository.save(replacement);

        List<PokemonMovementsModel> updated = new ArrayList<>(existing);
        updated.add(replacement);
        updated.sort(Comparator.comparing(PokemonMovementsModel::getSlot));
        return toMovementsDto(pokemon, updated);
    }

    @Transactional
    public void clearMovementsById(Long id) {
        RegisteredPokemonModel pokemon = findPokemonByIdOrThrow(id);
        pokemonMovementsRepository.deleteByIdPokemonId(pokemon.getId());
    }

    private PokemonMovementsDto appendMovements(RegisteredPokemonModel pokemon, List<String> incomingMovements) {
        List<MovementModel> resolvedMovements = resolveCatalogMovements(incomingMovements);

        List<PokemonMovementsModel> existing =
                pokemonMovementsRepository.findByIdPokemonIdOrderBySlotAsc(pokemon.getId());

        Set<Long> seenIds = existing.stream()
                .map(pm -> pm.getId().getMovementId())
                .collect(Collectors.toCollection(HashSet::new));

        for (MovementModel move : resolvedMovements) {
            if (!seenIds.add(move.getId())) {
                throw new MovementConflictException(
                        "Pokemon '" + pokemon.getName() + "' already has movement '" + move.getName() + "'");
            }
        }

        int freeSlots = MAX_MOVEMENTS - existing.size();
        if (resolvedMovements.size() > freeSlots) {
            throw new MovementConflictException(
                    "Pokemon '" + pokemon.getName() + "' only has " + freeSlots
                            + " movement slot(s) available (max " + MAX_MOVEMENTS + ")");
        }

        Set<Short> usedSlots = existing.stream()
                .map(PokemonMovementsModel::getSlot)
                .collect(Collectors.toSet());

        List<PokemonMovementsModel> newEntries = new ArrayList<>(resolvedMovements.size());
        short nextSlot = 1;
        for (MovementModel move : resolvedMovements) {
            while (usedSlots.contains(nextSlot)) {
                nextSlot++;
            }
            newEntries.add(PokemonMovementsModel.builder()
                    .id(PokemonMovementId.builder()
                            .pokemonId(pokemon.getId())
                            .movementId(move.getId())
                            .build())
                    .pokemon(pokemon)
                    .movement(move)
                    .slot(nextSlot)
                    .build());
            usedSlots.add(nextSlot);
        }

        pokemonMovementsRepository.saveAll(newEntries);

        List<PokemonMovementsModel> allMovements = new ArrayList<>(existing.size() + newEntries.size());
        allMovements.addAll(existing);
        allMovements.addAll(newEntries);
        allMovements.sort(Comparator.comparing(PokemonMovementsModel::getSlot));

        return toMovementsDto(pokemon, allMovements);
    }

    private RegisteredPokemonModel findPokemonByIdOrThrow(Long id) {
        return pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
    }

    private List<MovementModel> resolveCatalogMovements(List<String> rawNames) {
        if (rawNames.isEmpty()) {
            return List.of();
        }

        List<String> normalizedNames = rawNames.stream()
                .map(String::trim)
                .collect(Collectors.toList());

        Set<String> lowerLookup = normalizedNames.stream()
                .map(n -> n.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        Map<String, MovementModel> catalogByLowerName = movementRepository.findAllByLowerNameIn(lowerLookup).stream()
                .collect(Collectors.toMap(
                        m -> m.getName().toLowerCase(Locale.ROOT),
                        Function.identity(),
                        (first, second) -> first));

        List<MovementModel> resolvedMovements = new ArrayList<>(normalizedNames.size());
        for (String moveName : normalizedNames) {
            MovementModel catalogMove = catalogByLowerName.get(moveName.toLowerCase(Locale.ROOT));
            if (catalogMove == null) {
                throw new EntityNotFoundException(
                        "Movement '" + moveName + "' is not registered in movements catalog");
            }
            resolvedMovements.add(catalogMove);
        }
        return resolvedMovements;
    }

    private PokemonMovementsDto toMovementsDto(
            RegisteredPokemonModel pokemon,
            List<PokemonMovementsModel> movements) {
        List<String> movementNames = movements.stream()
                .map(pm -> pm.getMovement().getName())
                .collect(Collectors.toList());

        return PokemonMovementsDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .movements(movementNames)
                .build();
    }
}
