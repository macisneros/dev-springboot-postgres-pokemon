package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.config.OpenApiConfig;
import com.example.devspringbootpostgrespokemon.dto.EvolutionDto;
import com.example.devspringbootpostgrespokemon.dto.EvolutionRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonEvolutionResponseDto;
import com.example.devspringbootpostgrespokemon.service.PokemonEvolutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/pokemon")
@RequiredArgsConstructor
@Tag(name = OpenApiConfig.TAG_POKEMON_EVOLUTION)
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class PokemonEvolutionController {

    private final PokemonEvolutionService pokemonEvolutionService;

    @GetMapping("/{id}/evolution")
    @Operation(summary = "Consultar la fase actual, pre-evolución y evoluciones de un Pokémon por su ID")
    public ResponseEntity<PokemonEvolutionResponseDto> getEvolution(@PathVariable Long id) {
        return ResponseEntity.ok(pokemonEvolutionService.getEvolutionByPokemonId(id));
    }

    @PostMapping("/{id}/evolution")
    @Operation(summary = "Registrar una evolución para un Pokémon por su ID calculando automáticamente su fase")
    public ResponseEntity<EvolutionDto> createEvolution(
            @PathVariable Long id,
            @Valid @RequestBody EvolutionRequestDto request) {
        EvolutionDto created = pokemonEvolutionService.createEvolution(id, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    @PutMapping("/{id}/evolution")
    @Operation(summary = "Reemplazar la evolución de un Pokémon por su ID recalculando fases")
    public ResponseEntity<EvolutionDto> replaceEvolution(
            @PathVariable Long id,
            @Valid @RequestBody EvolutionRequestDto request) {
        return ResponseEntity.ok(pokemonEvolutionService.replaceEvolution(id, request));
    }

    @DeleteMapping("/{id}/evolution")
    @Operation(summary = "Eliminar evolución(es) de un Pokémon por su ID (opcionalmente filtrando por evolvedPokemonId)")
    public ResponseEntity<Void> deleteEvolution(
            @PathVariable Long id,
            @RequestParam(required = false) Long evolvedPokemonId) {
        pokemonEvolutionService.deleteEvolution(id, evolvedPokemonId);
        return ResponseEntity.noContent().build();
    }
}
