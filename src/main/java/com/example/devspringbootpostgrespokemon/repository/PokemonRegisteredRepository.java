package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PokemonRegisteredRepository extends JpaRepository<RegisteredPokemonModel, Long> {
}
