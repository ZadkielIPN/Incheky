package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.CajeroCreateRequest;
import org.handel.incheki.dtos.request.CajeroUpdateRequest;
import org.handel.incheki.dtos.response.CajeroResponse;
import org.handel.incheki.service.CajeroService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cajeros")
@RequiredArgsConstructor
public class CajeroController {
    private final CajeroService cajeroService;


        @Operation(summary = "Consultar un cajero por identificador", security = {})
        @Operation(summary = "Consultar un cajero por identificador", security = {})
    @GetMapping("/{id}")
    public ResponseEntity<CajeroResponse> getCajeroById(@PathVariable Long id) {
        CajeroResponse response = cajeroService.findById(id);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Listar cajeros con filtros y paginación", security = {})
        @Operation(summary = "Listar cajeros con filtros y paginación", security = {})
    @GetMapping
    public ResponseEntity<Page<CajeroResponse>> getAllCajeros(
            @RequestParam(required = false) String q, Pageable pageable) {
        Page<CajeroResponse> response = cajeroService.findAll(q, pageable);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Consultar un cajero mediante tarjeta NFC", security = {})
        @Operation(summary = "Consultar un cajero mediante tarjeta NFC", security = {})
    @GetMapping("/tarjeta-nfc")
    public ResponseEntity<CajeroResponse> getCajeroByTarjetaNfc(@RequestParam String uidNfc) {
        CajeroResponse response = cajeroService.findByUidNfc(uidNfc);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Registrar un cajero", security = {})
        @Operation(summary = "Registrar un cajero", security = {})
    @PostMapping
    public ResponseEntity<CajeroResponse> createCajero(@Valid @RequestBody CajeroCreateRequest request) {
        CajeroResponse response = cajeroService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

        @Operation(summary = "Actualizar un cajero", security = {})
        @Operation(summary = "Actualizar un cajero", security = {})
    @PutMapping("/{id}")
    public ResponseEntity<CajeroResponse> updateCajero(@PathVariable Long id, @Valid @RequestBody CajeroUpdateRequest request) {
        CajeroResponse response = cajeroService.update(id, request);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Eliminar un cajero", security = {})
        @Operation(summary = "Eliminar un cajero", security = {})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCajero(@PathVariable Long id) {
        cajeroService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
