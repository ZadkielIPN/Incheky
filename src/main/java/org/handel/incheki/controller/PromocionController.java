package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.PromocionRequest;
import org.handel.incheki.dtos.response.PromocionResponse;
import org.handel.incheki.service.PromocionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(("/api/promociones"))
@RequiredArgsConstructor
public class PromocionController {
    private final PromocionService promocionService;

    @Operation(summary = "Consultar una promoción por identificador", security = {})
    @GetMapping("/{id}")
    public ResponseEntity<PromocionResponse> getPromocionById(@PathVariable Long id) {
        PromocionResponse response = promocionService.findById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar promociones con filtros y paginación", security = {})
    @GetMapping
    public ResponseEntity<Page<PromocionResponse>> getAllPromociones(
            @RequestParam(required = false) String q, Pageable pageable) {
        Page<PromocionResponse> response = promocionService.findAll(q, pageable);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Registrar una promoción", security = {})
    @PostMapping
    public ResponseEntity<PromocionResponse> createPromocion(@Valid @RequestBody PromocionRequest request) {
        PromocionResponse response = promocionService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Actualizar una promoción", security = {})
    @PutMapping("/{id}")
    public ResponseEntity<PromocionResponse> updatePromocion(@PathVariable Long id, @Valid @RequestBody PromocionRequest request) {
        PromocionResponse response = promocionService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Desactivar una promoción y conservar sus relaciones", security = {})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePromocion(@PathVariable Long id) {
        promocionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
