package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.EvolutionModel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface EvolutionRepository extends JpaRepository<EvolutionModel, Long> {

    @EntityGraph(attributePaths = {"pokemon", "evolvedPokemon"})
    List<EvolutionModel> findByPokemonIdOrderByIdAsc(Long pokemonId);

    @EntityGraph(attributePaths = {"pokemon", "evolvedPokemon"})
    Optional<EvolutionModel> findByEvolvedPokemonId(Long evolvedPokemonId);

    @EntityGraph(attributePaths = {"pokemon", "evolvedPokemon"})
    @Query("SELECT e FROM EvolutionModel e WHERE e.pokemon.id IN :pokemonIds OR e.evolvedPokemon.id IN :pokemonIds ORDER BY e.id ASC")
    List<EvolutionModel> findAllRelatedByPokemonIds(@Param("pokemonIds") Collection<Long> pokemonIds);

    boolean existsByEvolvedPokemonId(Long evolvedPokemonId);

    Optional<EvolutionModel> findByPokemonIdAndEvolvedPokemonId(Long pokemonId, Long evolvedPokemonId);
}
