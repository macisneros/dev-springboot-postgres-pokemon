package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;

@Value
@AllArgsConstructor
@Builder
public class MovementDto {
    Long id;
    String name;
}
