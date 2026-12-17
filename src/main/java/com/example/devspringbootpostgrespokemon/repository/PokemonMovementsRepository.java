package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.PokemonMovementId;
import com.example.devspringbootpostgrespokemon.model.PokemonMovementsModel;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PokemonMovementsRepository extends JpaRepository<PokemonMovementsModel, PokemonMovementId> {

    @EntityGraph(attributePaths = "movement")
    List<PokemonMovementsModel> findByIdPokemonIdOrderBySlotAsc(Long pokemonId);

    @EntityGraph(attributePaths = "movement")
    List<PokemonMovementsModel> findByIdPokemonIdInOrderByIdPokemonIdAscSlotAsc(Collection<Long> pokemonIds);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM PokemonMovementsModel pm WHERE pm.id.movementId = :movementId")
    void deleteByIdMovementId(@Param("movementId") Long movementId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM PokemonMovementsModel pm WHERE pm.id.pokemonId = :pokemonId")
    void deleteByIdPokemonId(@Param("pokemonId") Long pokemonId);
}
