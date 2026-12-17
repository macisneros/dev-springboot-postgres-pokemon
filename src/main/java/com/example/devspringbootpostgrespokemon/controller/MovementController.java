package com.example.devspringbootpostgrespokemon.controller;

import com.example.devspringbootpostgrespokemon.config.OpenApiConfig;
import com.example.devspringbootpostgrespokemon.dto.MovementDto;
import com.example.devspringbootpostgrespokemon.dto.MovementRequestDto;
import com.example.devspringbootpostgrespokemon.service.MovementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Pattern;
import java.util.List;

@RestController
@RequestMapping("/movements")
@RequiredArgsConstructor
@Validated
@Tag(name = OpenApiConfig.TAG_MOVEMENTS)
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH_SCHEME)
public class MovementController {

    private final MovementService movementService;

    @GetMapping
    @Operation(summary = "Listar los movimientos del catálogo (con filtro opcional por coincidencia parcial en name)")
    public ResponseEntity<List<MovementDto>> getMovements(
            @RequestParam(required = false)
            @Pattern(regexp = ".*\\S.*", message = "Movement name filter cannot be blank") String name) {
        return ResponseEntity.ok(movementService.getMovements(name));
    }

    @PostMapping
    @Operation(summary = "Registrar un nuevo movimiento en el catálogo maestro")
    public ResponseEntity<MovementDto> createMovement(@Valid @RequestBody MovementRequestDto request) {
        MovementDto created = movementService.createMovement(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(created);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar un movimiento del catálogo maestro por su ID")
    public ResponseEntity<Void> deleteMovement(@PathVariable Long id) {
        movementService.deleteMovement(id);
        return ResponseEntity.noContent().build();
    }
}
