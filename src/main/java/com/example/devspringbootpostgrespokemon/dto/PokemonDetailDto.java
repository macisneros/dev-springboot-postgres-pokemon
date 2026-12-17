package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@AllArgsConstructor
@Builder
public class PokemonDetailDto {
    Long id;
    String name;
    List<String> movements;
    StatisticsSummary statistics;
    EvolutionSummary evolution;

    @Value
    @AllArgsConstructor
    @Builder
    public static class StatisticsSummary {
        Integer health;
        Integer attack;
        Integer defense;
        Integer specialAttack;
        Integer specialDefense;
        Integer velocity;
    }

    @Value
    @AllArgsConstructor
    @Builder
    public static class EvolutionSummary {
        short currentStage;
        PokemonDto evolvesFrom;
        List<PokemonDto> evolvesTo;
    }
}
