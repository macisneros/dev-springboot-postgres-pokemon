package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.config.OpenApiConfig;
import com.example.devspringbootpostgrespokemon.dto.LoginRequestDto;
import com.example.devspringbootpostgrespokemon.dto.TokenResponseDto;
import com.example.devspringbootpostgrespokemon.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = OpenApiConfig.TAG_AUTH)
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuario y emitir un token JWT Bearer")
    public TokenResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        return authService.login(request);
    }
}
