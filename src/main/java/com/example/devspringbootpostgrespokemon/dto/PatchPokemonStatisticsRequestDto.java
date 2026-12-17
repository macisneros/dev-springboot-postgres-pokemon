package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.Min;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PatchPokemonStatisticsRequestDto {

    @Min(value = 1, message = "Health must be at least 1")
    private Integer health;

    @Min(value = 1, message = "Attack must be at least 1")
    private Integer attack;

    @Min(value = 1, message = "Defense must be at least 1")
    private Integer defense;

    @Min(value = 1, message = "Special attack must be at least 1")
    private Integer specialAttack;

    @Min(value = 1, message = "Special defense must be at least 1")
    private Integer specialDefense;

    @Min(value = 1, message = "Velocity must be at least 1")
    private Integer velocity;
}
