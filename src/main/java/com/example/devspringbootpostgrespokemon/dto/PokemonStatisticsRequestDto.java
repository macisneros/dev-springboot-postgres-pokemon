package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PokemonStatisticsRequestDto {

    @NotNull(message = "Health is required")
    @Min(value = 1, message = "Health must be at least 1")
    private Integer health;

    @NotNull(message = "Attack is required")
    @Min(value = 1, message = "Attack must be at least 1")
    private Integer attack;

    @NotNull(message = "Defense is required")
    @Min(value = 1, message = "Defense must be at least 1")
    private Integer defense;

    @NotNull(message = "Special attack is required")
    @Min(value = 1, message = "Special attack must be at least 1")
    private Integer specialAttack;

    @NotNull(message = "Special defense is required")
    @Min(value = 1, message = "Special defense must be at least 1")
    private Integer specialDefense;

    @NotNull(message = "Velocity is required")
    @Min(value = 1, message = "Velocity must be at least 1")
    private Integer velocity;
}
