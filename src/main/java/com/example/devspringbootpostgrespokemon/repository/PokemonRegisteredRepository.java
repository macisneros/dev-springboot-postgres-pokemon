package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PokemonRegisteredRepository extends JpaRepository<RegisteredPokemonModel, Long> {
    boolean existsByNameIgnoreCase(String name);

    List<RegisteredPokemonModel> findAllByNameIgnoreCase(String name);
}
