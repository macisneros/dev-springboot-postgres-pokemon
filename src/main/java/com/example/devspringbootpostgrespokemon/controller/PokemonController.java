package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.config.OpenApiConfig;
import com.example.devspringbootpostgrespokemon.dto.PokemonDetailDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonRequestDto;
import com.example.devspringbootpostgrespokemon.service.PokemonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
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
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Pattern;

@RestController
@RequestMapping("/pokemon")
@RequiredArgsConstructor
@Validated
@Tag(name = OpenApiConfig.TAG_POKEMON)
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class PokemonController {

    private final PokemonService pokemonService;

    @GetMapping("/all")
    @Operation(summary = "Listar Pokémon registrados con sus movimientos, estadísticas y evolución (filtro opcional por name y paginado opcional)")
    public ResponseEntity<?> getPokemonList(
            @RequestParam(required = false)
            @Pattern(regexp = ".*\\S.*", message = "Pokemon name filter cannot be blank") String name,
            @RequestParam(required = false)
            @Min(value = 1, message = "Page must be at least 1") Integer page,
            @RequestParam(required = false)
            @Min(value = 1, message = "Limit must be between 1 and 100")
            @Max(value = 100, message = "Limit must be between 1 and 100") Integer limit) {
        if (page != null || limit != null) {
            return ResponseEntity.ok(pokemonService.getRegisteredPokemonsPaged(name, page, limit));
        }
        return ResponseEntity.ok(pokemonService.getRegisteredPokemons(name));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un Pokémon registrado por su ID con sus movimientos, estadísticas y evolución")
    public ResponseEntity<PokemonDetailDto> getPokemon(@PathVariable Long id) {
        PokemonDetailDto pokemonDto = pokemonService.getSpecificRegisteredPokemon(id);

        return ResponseEntity
                .ok()
                .body(pokemonDto);
    }

    @PostMapping
    @Operation(summary = "Registrar un nuevo Pokémon por nombre")
    public ResponseEntity<PokemonDto> createPokemon(@Valid @RequestBody PokemonRequestDto request) {
        PokemonDto created = pokemonService.createPokemon(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar el nombre de un Pokémon por su ID")
    public ResponseEntity<PokemonDto> updatePokemon(
            @PathVariable Long id,
            @Valid @RequestBody PokemonRequestDto request) {
        return ResponseEntity.ok(pokemonService.updatePokemon(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un Pokémon registrado por su ID")
    public ResponseEntity<Void> deletePokemon(@PathVariable Long id) {
        pokemonService.deletePokemon(id);
        return ResponseEntity.noContent().build();
    }
}
