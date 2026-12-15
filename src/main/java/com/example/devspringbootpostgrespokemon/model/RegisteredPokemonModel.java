package com.example.devspringbootpostgrespokemon.model;

import javax.persistence.*;

@Entity
@Table(name = "registered_pokemons")
public class RegisteredPokemonModel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;

    public void setId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getName() {
        return this.name;
    }
}
