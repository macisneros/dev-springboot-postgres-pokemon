package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MovementRequestDto {

    @NotBlank(message = "Movement name is required")
    @Size(max = 100, message = "Movement name must be at most 100 characters")
    private String name;
}
