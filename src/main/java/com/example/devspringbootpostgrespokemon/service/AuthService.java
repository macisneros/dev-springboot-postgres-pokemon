package com.example.devspringbootpostgrespokemon.service;

import com.example.devspringbootpostgrespokemon.dto.LoginRequestDto;
import com.example.devspringbootpostgrespokemon.dto.TokenResponseDto;
import com.example.devspringbootpostgrespokemon.security.JwtTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;

//    public AuthService(AuthenticationManager authenticationManager, JwtTokenService jwtTokenService) {
//        this.authenticationManager = authenticationManager;
//        this.jwtTokenService = jwtTokenService;
//    }

    /**
     * Valida las credenciales y emite un token de acceso.
     *
     * @throws org.springframework.security.core.AuthenticationException si las credenciales no son válidas
     */
    public TokenResponseDto login(LoginRequestDto request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        return jwtTokenService.generateToken(authentication);
    }
}
