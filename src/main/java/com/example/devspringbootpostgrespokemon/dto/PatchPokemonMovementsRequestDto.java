package com.example.devspringbootpostgrespokemon.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PatchPokemonMovementsRequestDto {

    @Size(max = 6, message = "Cannot patch more than 6 slots")
    private List<@Valid MovementSlotPatch> movements;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MovementSlotPatch {

        @NotNull(message = "Slot is required")
        @Min(value = 1, message = "Slot must be between 1 and 6")
        @Max(value = 6, message = "Slot must be between 1 and 6")
        private Short slot;

        @NotBlank(message = "Movement name is required")
        @Size(max = 100, message = "Movement name must be at most 100 characters")
        private String name;
    }
}
