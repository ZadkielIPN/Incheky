package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.ProveedorRequest;
import org.handel.incheki.dtos.response.ProveedorResponse;
import org.handel.incheki.service.ProveedorService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/proveedores")
@RequiredArgsConstructor
public class ProveedorController {
    private final ProveedorService proveedorService;

    @Operation(summary = "Consultar un proveedor por identificador", security = {})
    @GetMapping("/{id}")
    public ResponseEntity<ProveedorResponse> getProveedorById(@PathVariable Long id) {
        ProveedorResponse response = proveedorService.findById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar proveedores con filtros y paginación", security = {})
    @GetMapping
    public ResponseEntity<Page<ProveedorResponse>> getAllProveedores(
            @RequestParam(required = false) String q, Pageable pageable) {
        Page<ProveedorResponse> response = proveedorService.findAll(q, pageable);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Registrar un proveedor", security = {})
    @PostMapping
    public ResponseEntity<ProveedorResponse> createProveedor(@Valid @RequestBody ProveedorRequest request) {
        ProveedorResponse response = proveedorService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Actualizar un proveedor", security = {})
    @PutMapping("/{id}")
    public ResponseEntity<ProveedorResponse> updateProveedor(@PathVariable Long id, @Valid @RequestBody ProveedorRequest request) {
        ProveedorResponse response = proveedorService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Desactivar un proveedor sin borrar sus abastecimientos", security = {})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProveedor(@PathVariable Long id) {
        proveedorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
