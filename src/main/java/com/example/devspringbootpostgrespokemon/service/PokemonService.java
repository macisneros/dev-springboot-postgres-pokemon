package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import com.example.devspringbootpostgrespokemon.repository.PokemonRegisteredRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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
                .map(pokemon -> new PokemonDto(
                        pokemon.getId(),
                        pokemon.getName()
                ))
                .collect(Collectors.toList());
    }

    public PokemonDto getSpecificRegisteredPokemon(Long id) {
        return pokemonRegisteredRepository.findById(id)
                .map(pokemon -> new PokemonDto(
                        pokemon.getId(),
                        pokemon.getName()
                ))
                .orElseThrow(() -> new EntityNotFoundException("Pokemon not registered"));
    }
}
