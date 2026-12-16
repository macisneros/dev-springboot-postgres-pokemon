package com.example.devspringbootpostgrespokemon.dto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.ToString;
import lombok.Value;

@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class TokenResponseDto {

    private static final String BEARER = "Bearer";

    @ToString.Exclude
    String accessToken;
    String tokenType;
    long expiresIn;

    public static TokenResponseDto bearer(String accessToken, long expiresInSeconds) {
        return new TokenResponseDto(accessToken, BEARER, expiresInSeconds);
    }
}
