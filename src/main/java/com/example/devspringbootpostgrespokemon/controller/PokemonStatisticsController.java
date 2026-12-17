package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.config.OpenApiConfig;
import com.example.devspringbootpostgrespokemon.dto.PatchPokemonStatisticsRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonStatisticsDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonStatisticsRequestDto;
import com.example.devspringbootpostgrespokemon.service.PokemonStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@Tag(name = OpenApiConfig.TAG_POKEMON_STATISTICS)
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class PokemonStatisticsController {

    private final PokemonStatisticsService pokemonStatisticsService;

    @GetMapping("/{id}/statistics")
    @Operation(summary = "Consultar las 6 estadísticas de un Pokémon por su ID")
    public ResponseEntity<PokemonStatisticsDto> getStatistics(@PathVariable Long id) {
        return ResponseEntity.ok(pokemonStatisticsService.getStatistics(id));
    }

    @PostMapping("/{id}/statistics")
    @Operation(summary = "Registrar las 6 estadísticas de un Pokémon por su ID")
    public ResponseEntity<PokemonStatisticsDto> createStatistics(
            @PathVariable Long id,
            @Valid @RequestBody PokemonStatisticsRequestDto request) {
        PokemonStatisticsDto created = pokemonStatisticsService.createStatistics(id, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    @PutMapping("/{id}/statistics")
    @Operation(summary = "Reemplazar por completo las 6 estadísticas de un Pokémon por su ID")
    public ResponseEntity<PokemonStatisticsDto> replaceStatistics(
            @PathVariable Long id,
            @Valid @RequestBody PokemonStatisticsRequestDto request) {
        return ResponseEntity.ok(pokemonStatisticsService.replaceStatistics(id, request));
    }

    @PatchMapping("/{id}/statistics")
    @Operation(summary = "Actualizar parcialmente una o más estadísticas de un Pokémon por su ID")
    public ResponseEntity<PokemonStatisticsDto> patchStatistics(
            @PathVariable Long id,
            @Valid @RequestBody PatchPokemonStatisticsRequestDto request) {
        return ResponseEntity.ok(pokemonStatisticsService.patchStatistics(id, request));
    }

    @DeleteMapping("/{id}/statistics")
    @Operation(summary = "Eliminar las estadísticas de un Pokémon por su ID")
    public ResponseEntity<Void> deleteStatistics(@PathVariable Long id) {
        pokemonStatisticsService.deleteStatistics(id);
        return ResponseEntity.noContent().build();
    }
}
