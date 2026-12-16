package com.example.devspringbootpostgrespokemon.exception;

public class DuplicatePokemonException extends RuntimeException {

    public DuplicatePokemonException(String message) {
        super(message);
    }
}
