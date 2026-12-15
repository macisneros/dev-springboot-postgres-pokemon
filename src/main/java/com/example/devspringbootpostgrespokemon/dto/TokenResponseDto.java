package com.example.devspringbootpostgrespokemon.dto;

public class TokenResponseDto {

    private static final String BEARER = "Bearer";

    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;

    private TokenResponseDto(String accessToken, String tokenType, long expiresIn) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.expiresIn = expiresIn;
    }

    public static TokenResponseDto bearer(String accessToken, long expiresInSeconds) {
        return new TokenResponseDto(accessToken, BEARER, expiresInSeconds);
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresIn() {
        return expiresIn;
    }
}
