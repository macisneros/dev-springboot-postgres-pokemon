package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.config.CacheConfig;
import com.example.devspringbootpostgrespokemon.dto.MovementDto;
import com.example.devspringbootpostgrespokemon.dto.MovementRequestDto;
import com.example.devspringbootpostgrespokemon.exception.MovementConflictException;
import com.example.devspringbootpostgrespokemon.model.MovementModel;
import com.example.devspringbootpostgrespokemon.repository.MovementRepository;
import com.example.devspringbootpostgrespokemon.repository.PokemonMovementsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MovementService {

    private final MovementRepository movementRepository;
    private final PokemonMovementsRepository pokemonMovementsRepository;

    @Transactional(readOnly = true)
    @Cacheable(
            value = CacheConfig.MOVEMENTS_CATALOG,
            key = "#name == null ? '' : #name.trim().toLowerCase()"
    )
    public List<MovementDto> getMovements(String name) {
        List<MovementModel> movements = (name == null)
                ? movementRepository.findAll()
                : movementRepository.findByNameContainingIgnoreCase(name.trim());

        return movements.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional
    @CacheEvict(value = CacheConfig.MOVEMENTS_CATALOG, allEntries = true)
    public MovementDto createMovement(MovementRequestDto request) {
        String normalizedName = request.getName().trim();
        if (movementRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new MovementConflictException(
                    "Movement '" + normalizedName + "' is already registered");
        }

        MovementModel saved = movementRepository.save(
                MovementModel.builder()
                        .name(normalizedName)
                        .build()
        );

        return toDto(saved);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(value = CacheConfig.MOVEMENTS_CATALOG, allEntries = true),
            @CacheEvict(value = CacheConfig.POKEMON_DETAIL, allEntries = true),
            @CacheEvict(value = CacheConfig.POKEMON_LIST, allEntries = true)
    })
    public void deleteMovement(Long id) {
        MovementModel movement = movementRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Movement not registered"));
        pokemonMovementsRepository.deleteByIdMovementId(id);
        movementRepository.delete(movement);
    }

    private MovementDto toDto(MovementModel movement) {
        return MovementDto.builder()
                .id(movement.getId())
                .name(movement.getName())
                .build();
    }
}
