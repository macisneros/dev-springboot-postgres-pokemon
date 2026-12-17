package com.example.devspringbootpostgrespokemon.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.Column;
import javax.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Builder
public class PokemonMovementId implements Serializable {

    private static final long serialVersionUID = 1L;

    @Column(name = "pokemon_id", nullable = false)
    private Long pokemonId;

    @Column(name = "movement_id", nullable = false)
    private Long movementId;
}
