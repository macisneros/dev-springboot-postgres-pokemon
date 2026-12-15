package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.service.AuthService;
import com.example.devspringbootpostgrespokemon.dto.LoginRequestDto;
import com.example.devspringbootpostgrespokemon.dto.TokenResponseDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private AuthService authService;
    
    @PostMapping("/login")
    public TokenResponseDto login(@Valid @RequestBody LoginRequestDto request) {
        return authService.login(request);
    }
}
