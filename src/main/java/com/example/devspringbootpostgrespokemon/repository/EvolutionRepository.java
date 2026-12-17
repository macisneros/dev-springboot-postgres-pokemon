package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.EvolutionModel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EvolutionRepository extends JpaRepository<EvolutionModel, Long> {

    @EntityGraph(attributePaths = {"pokemon", "evolvedPokemon"})
    List<EvolutionModel> findByPokemonIdOrderByIdAsc(Long pokemonId);

    @EntityGraph(attributePaths = {"pokemon", "evolvedPokemon"})
    Optional<EvolutionModel> findByEvolvedPokemonId(Long evolvedPokemonId);

    boolean existsByEvolvedPokemonId(Long evolvedPokemonId);

    Optional<EvolutionModel> findByPokemonIdAndEvolvedPokemonId(Long pokemonId, Long evolvedPokemonId);
}
