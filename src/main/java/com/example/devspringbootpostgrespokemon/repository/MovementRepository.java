package com.example.devspringbootpostgrespokemon.repository;

import com.example.devspringbootpostgrespokemon.model.MovementModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface MovementRepository extends JpaRepository<MovementModel, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<MovementModel> findByNameContainingIgnoreCase(String name);

    @Query("select m from MovementModel m where lower(m.name) in :lowerNames")
    List<MovementModel> findAllByLowerNameIn(@Param("lowerNames") Collection<String> lowerNames);
}
