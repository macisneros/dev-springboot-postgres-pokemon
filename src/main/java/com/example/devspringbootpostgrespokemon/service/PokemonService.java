package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.dto.CreatePokemonRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
import com.example.devspringbootpostgrespokemon.exception.DuplicatePokemonException;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.stream.Collectors;

// @RequiredArgsConstructor:
// This tag avoids the initializing of constructor with
// the repositories if not then the constructor has to be
// initialized with the repos as parameters

@Service
@RequiredArgsConstructor
public class PokemonService {

//    public PokemonService(PokemonRegisteredRepository pokemonRegisteredRepository) {
//        this.pokemonRegisteredRepository = pokemonRegisteredRepository;
//    }

    // the keyword final here is very important,
    // if not found, springboot crashes
    private final PokemonRegisteredRepository pokemonRegisteredRepository;

    public List<PokemonDto> getRegisteredPokemons() {
        return pokemonRegisteredRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public PokemonDto getSpecificRegisteredPokemon(Long id) {
        return pokemonRegisteredRepository.findById(id)
                .map(this::toDto)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
    }

    @Transactional
    public PokemonDto createPokemon(CreatePokemonRequestDto request) {
        String normalizedName = request.getName().trim();
        if (pokemonRegisteredRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new DuplicatePokemonException(
                    "Pokemon '" + normalizedName + "' is already registered");
        }

        RegisteredPokemonModel saved =
                pokemonRegisteredRepository.save(
                        RegisteredPokemonModel.builder()
                                .name(normalizedName)
                                .build()
                );

        return toDto(saved);
    }

    @Transactional
    public void deletePokemon(Long id) {
        RegisteredPokemonModel pokemon = pokemonRegisteredRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
        pokemonRegisteredRepository.delete(pokemon);
    }

    @Transactional
    public void deletePokemonByName(String name) {
        String normalizedName = name.trim();
        List<RegisteredPokemonModel> matches =
                pokemonRegisteredRepository.findAllByNameIgnoreCase(normalizedName);
        if (matches.isEmpty()) {
            throw new EntityNotFoundException("Pokemon not registered");
        }
        pokemonRegisteredRepository.deleteAll(matches);
    }

    private PokemonDto toDto(RegisteredPokemonModel pokemon) {
        return PokemonDto.builder()
                .id(pokemon.getId())
                .name(pokemon.getName())
                .build();
    }
}
