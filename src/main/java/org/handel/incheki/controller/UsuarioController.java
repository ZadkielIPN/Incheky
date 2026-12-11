package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.handel.incheki.dtos.request.TarjetaNfcRequest;
import org.handel.incheki.dtos.request.UsuarioEstadoRequest;
import org.handel.incheki.dtos.response.UsuarioResponse;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.service.UsuarioService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioService usuarioService;

    @Operation(summary = "Consultar un usuario por identificador", security = {})
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> getUsuarioById(@PathVariable Long id) {
        UsuarioResponse response = usuarioService.findById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar usuarios con filtros y paginación", security = {})
    @GetMapping
    public ResponseEntity<Page<UsuarioResponse>> getAllUsuarios(@RequestParam(required = false) Rol rol,
                                                                @RequestParam(required = false) String q,
                                                                Pageable pageable) {
        Page<UsuarioResponse> response = usuarioService.findAll(rol, q, pageable);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Asignar una tarjeta NFC a un usuario", security = {})
    @PatchMapping("/{id}/tarjeta-nfc")
    public ResponseEntity<UsuarioResponse> asignarTarjetaNfc(
            @PathVariable Long id,
            @Valid @RequestBody TarjetaNfcRequest request) {
        UsuarioResponse response = usuarioService.asignarTarjetaNfc(id, request.getUidNfc());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Desactivar un usuario", security = {})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUsuario(@PathVariable Long id) {
        usuarioService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Cambiar el estado de un usuario", security = {})
    @PatchMapping("/{id}/estado")
    public ResponseEntity<UsuarioResponse> updateEstadoUsuario(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioEstadoRequest request) {
        return ResponseEntity.ok(usuarioService.updateActive(id, request.getActivo()));
    }
}
