package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.AdministradorCreateRequest;
import org.handel.incheki.dtos.request.AdministradorUpdateRequest;
import org.handel.incheki.dtos.response.AdministradorResponse;
import org.handel.incheki.service.AdministradorService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/administradores")
@RequiredArgsConstructor
public class AdministradorController {
    private final AdministradorService administradorService;


        @Operation(summary = "Consultar un administrador por identificador", security = {})
        @Operation(summary = "Consultar un administrador por identificador", security = {})
    @GetMapping("/{id}")
    public ResponseEntity<AdministradorResponse> getAdministradorById(@PathVariable Long id) {
        AdministradorResponse response = administradorService.findById(id);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Listar administradores con filtros y paginación", security = {})
        @Operation(summary = "Listar administradores con filtros y paginación", security = {})
    @GetMapping
    public ResponseEntity<Page<AdministradorResponse>> getAllAdministradors(
            @RequestParam(required = false) String q, Pageable pageable) {
        Page<AdministradorResponse> response = administradorService.findAll(q, pageable);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Registrar un administrador", security = {})
        @Operation(summary = "Registrar un administrador", security = {})
    @PostMapping
    public ResponseEntity<AdministradorResponse> createAdministrador(@Valid @RequestBody AdministradorCreateRequest request) {
        AdministradorResponse response = administradorService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

        @Operation(summary = "Actualizar un administrador", security = {})
        @Operation(summary = "Actualizar un administrador", security = {})
    @PutMapping("/{id}")
    public ResponseEntity<AdministradorResponse> updateAdministrador(@PathVariable Long id, @Valid @RequestBody AdministradorUpdateRequest request) {
        AdministradorResponse response = administradorService.update(id, request);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Eliminar un administrador", security = {})
        @Operation(summary = "Eliminar un administrador", security = {})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAdministrador(@PathVariable Long id) {
        administradorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
