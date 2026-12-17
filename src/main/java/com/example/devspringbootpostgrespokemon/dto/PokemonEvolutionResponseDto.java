package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@AllArgsConstructor
@Builder
public class PokemonEvolutionResponseDto {
    Long id;
    String name;
    short currentStage;
    PokemonDto evolvesFrom;
    List<PokemonDto> evolvesTo;
}
