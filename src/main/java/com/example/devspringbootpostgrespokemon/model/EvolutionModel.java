package com.example.devspringbootpostgrespokemon.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OneToOne;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

@Entity
@Table(
        name = "evolution",
        uniqueConstraints = {
                @UniqueConstraint(name = "evolution_evolved_pokemon_uk", columnNames = "evolved_pokemon_id"),
                @UniqueConstraint(name = "evolution_pair_uk", columnNames = {"pokemon_id", "evolved_pokemon_id"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvolutionModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pokemon_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private RegisteredPokemonModel pokemon;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evolved_pokemon_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private RegisteredPokemonModel evolvedPokemon;

    @Column(name = "current_stage", nullable = false)
    private Short currentStage;
}
