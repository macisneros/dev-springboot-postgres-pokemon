package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.config.OpenApiConfig;
import com.example.devspringbootpostgrespokemon.dto.CreatePokemonRequestDto;
import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.util.List;

@RestController
@RequestMapping("/pokemon")
@RequiredArgsConstructor
@Validated
@Tag(name = "Pokemon", description = "Consulta, registro y eliminación de Pokémon")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class PokemonController {

    private final PokemonService pokemonService;

    @GetMapping("/all")
    @Operation(summary = "Listar todos los Pokémon registrados (roles USER, ADMIN)")
    public ResponseEntity<List<PokemonDto>> getPokemonList() {
        return ResponseEntity
                .ok()
                .body(pokemonService.getRegisteredPokemons());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un Pokémon registrado por su ID (roles USER, ADMIN)")
    public ResponseEntity<PokemonDto> getPokemon(@PathVariable Long id) {
        PokemonDto pokemonDto = pokemonService.getSpecificRegisteredPokemon(id);

        return ResponseEntity
                .ok()
                .body(pokemonDto);
    }

    @PostMapping
    @Operation(summary = "Registrar un nuevo Pokémon por nombre (rol ADMIN)")
    public ResponseEntity<PokemonDto> createPokemon(@Valid @RequestBody CreatePokemonRequestDto request) {
        PokemonDto created = pokemonService.createPokemon(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un Pokémon registrado por su ID (rol ADMIN)")
    public ResponseEntity<Void> deletePokemon(@PathVariable Long id) {
        pokemonService.deletePokemon(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(params = "name")
    @Operation(summary = "Eliminar un Pokémon registrado por su nombre (rol ADMIN)")
    public ResponseEntity<Void> deletePokemonByName(
            @RequestParam @NotBlank(message = "Pokemon name is required") String name) {
        pokemonService.deletePokemonByName(name);
        return ResponseEntity.noContent().build();
    }
}
