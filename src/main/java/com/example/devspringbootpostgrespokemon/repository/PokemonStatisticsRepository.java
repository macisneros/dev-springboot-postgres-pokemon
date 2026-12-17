package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.PokemonStatisticsModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PokemonStatisticsRepository extends JpaRepository<PokemonStatisticsModel, Long> {
}
