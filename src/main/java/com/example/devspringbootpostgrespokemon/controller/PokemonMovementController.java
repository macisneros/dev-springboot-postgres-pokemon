package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.config.OpenApiConfig;
import com.example.devspringbootpostgrespokemon.dto.PatchPokemonMovementsRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonMovementsDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonMovementsRequestDto;
import com.example.devspringbootpostgrespokemon.service.PokemonMovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/pokemon")
@RequiredArgsConstructor
@Tag(name = OpenApiConfig.TAG_POKEMON_MOVEMENTS)
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class PokemonMovementController {

    private final PokemonMovementService pokemonMovementService;

    @PostMapping("/{id}/movements")
    @Operation(summary = "Agregar nuevos movimientos a un Pokémon por su ID hasta completar 6 slots")
    public ResponseEntity<PokemonMovementsDto> addMovementsById(
            @PathVariable Long id,
            @Valid @RequestBody PokemonMovementsRequestDto request) {
        return ResponseEntity.ok(pokemonMovementService.addMovementsById(id, request));
    }

    @PutMapping("/{id}/movements")
    @Operation(summary = "Reemplazar por completo los movimientos de un Pokémon por su ID")
    public ResponseEntity<PokemonMovementsDto> replaceMovementsById(
            @PathVariable Long id,
            @Valid @RequestBody PokemonMovementsRequestDto request) {
        return ResponseEntity.ok(pokemonMovementService.replaceMovementsById(id, request));
    }

    @PatchMapping("/{id}/movements")
    @Operation(summary = "Modificar los movimientos en los slots indicados (1-6) de un Pokémon por su ID")
    public ResponseEntity<PokemonMovementsDto> patchMovementsById(
            @PathVariable Long id,
            @Valid @RequestBody PatchPokemonMovementsRequestDto request) {
        return ResponseEntity.ok(pokemonMovementService.patchMovementsById(id, request));
    }

    @DeleteMapping("/{id}/movements")
    @Operation(summary = "Eliminar todos los movimientos asignados a un Pokémon por su ID")
    public ResponseEntity<Void> clearMovementsById(@PathVariable Long id) {
        pokemonMovementService.clearMovementsById(id);
        return ResponseEntity.noContent().build();
    }
}
