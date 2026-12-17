package com.example.devspringbootpostgrespokemon.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import javax.persistence.Column;
import javax.persistence.EmbeddedId;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.MapsId;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

@Entity
@Table(
        name = "pokemon_movements",
        uniqueConstraints = @UniqueConstraint(
                name = "pokemon_movements_pokemon_slot_uk",
                columnNames = {"pokemon_id", "slot"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PokemonMovementsModel {

    @EmbeddedId
    private PokemonMovementId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("pokemonId")
    @JoinColumn(name = "pokemon_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private RegisteredPokemonModel pokemon;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("movementId")
    @JoinColumn(name = "movement_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private MovementModel movement;

    @Column(name = "slot", nullable = false)
    private Short slot;
}
