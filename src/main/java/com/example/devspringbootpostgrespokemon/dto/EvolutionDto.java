package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;

@Value
@AllArgsConstructor
@Builder
public class EvolutionDto {
    Long id;
    PokemonDto pokemon;
    PokemonDto evolvedPokemon;
    short currentStage;
    short evolvedStage;
}
