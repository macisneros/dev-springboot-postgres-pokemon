package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PokemonMovementsRequestDto {

    @NotEmpty(message = "At least one movement is required")
    @Size(max = 6, message = "Cannot assign more than 6 movements")
    private List<
            @NotBlank(message = "Movement name cannot be blank")
            @Size(max = 100, message = "Movement name must be at most 100 characters")
            String> movements;
}
