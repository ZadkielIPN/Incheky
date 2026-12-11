package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.ClienteCreateRequest;
import org.handel.incheki.dtos.request.ClienteUpdateRequest;
import org.handel.incheki.dtos.response.ClienteResponse;
import org.handel.incheki.service.ClienteService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {
    private final ClienteService clienteService;

        @Operation(summary = "Consultar un cliente por identificador", security = {})
        @Operation(summary = "Consultar un cliente por identificador", security = {})
    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> getClienteById(@PathVariable Long id) {
        ClienteResponse response = clienteService.findById(id);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Listar clientes con filtros y paginación", security = {})
        @Operation(summary = "Listar clientes con filtros y paginación", security = {})
    @GetMapping
    public ResponseEntity<Page<ClienteResponse>> getAllClientes(
            @RequestParam(required = false) String q, Pageable pageable) {
        Page<ClienteResponse> response = clienteService.findAll(q, pageable);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Consultar un cliente mediante tarjeta NFC", security = {})
        @Operation(summary = "Consultar un cliente mediante tarjeta NFC", security = {})
    @GetMapping("/tarjeta-nfc")
    public ResponseEntity<ClienteResponse> getClienteByTarjetaNfc(@RequestParam String uidNfc) {
        ClienteResponse response = clienteService.findByUidNfc(uidNfc);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Registrar un cliente", security = {})
        @Operation(summary = "Registrar un cliente", security = {})
    @PostMapping
    public ResponseEntity<ClienteResponse> createCliente(@Valid @RequestBody ClienteCreateRequest request) {
        ClienteResponse response = clienteService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

        @Operation(summary = "Actualizar un cliente", security = {})
        @Operation(summary = "Actualizar un cliente", security = {})
    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponse> updateCliente(@PathVariable Long id, @Valid @RequestBody ClienteUpdateRequest request) {
        ClienteResponse response = clienteService.update(id, request);
        return ResponseEntity.ok(response);
    }

        @Operation(summary = "Eliminar un cliente", security = {})
        @Operation(summary = "Eliminar un cliente", security = {})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCliente(@PathVariable Long id) {
        clienteService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
