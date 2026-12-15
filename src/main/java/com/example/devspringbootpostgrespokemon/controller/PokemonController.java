package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.dto.PokemonDto;
import com.example.devspringbootpostgrespokemon.service.PokemonService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.net.http.HttpResponse;
import java.util.List;

@RestController
@RequestMapping("/pokemon")
public class PokemonController {

    @Autowired
    private PokemonService pokemonService;

//    public PokemonController(PokemonService pokemonService) {
//        this.pokemonService = pokemonService;
//    }

    @GetMapping("/all")
    public ResponseEntity<List<PokemonDto>> getPokemonList() {
        return ResponseEntity
                .ok()
                .body(pokemonService.getRegisteredPokemons());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PokemonDto> getPokemon(@PathVariable Long id) {
        PokemonDto pokemonDto =
                pokemonService.getSpecificRegisteredPokemon(id);

        return ResponseEntity
                .ok()
                .body(pokemonDto);
    }
}
