package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;

@Value
@AllArgsConstructor
@Builder
public class PokemonStatisticsDto {
    Long id;
    String name;
    Integer health;
    Integer attack;
    Integer defense;
    Integer specialAttack;
    Integer specialDefense;
    Integer velocity;
}
