package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.RegisteredPokemonModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PokemonRegisteredRepository extends JpaRepository<RegisteredPokemonModel, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<RegisteredPokemonModel> findAllByOrderByIdAsc();

    List<RegisteredPokemonModel> findByNameContainingIgnoreCaseOrderByIdAsc(String name);

    Page<RegisteredPokemonModel> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
