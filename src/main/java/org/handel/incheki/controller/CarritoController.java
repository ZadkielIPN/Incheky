package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.request.CarritoItemRequest;
import org.handel.incheki.dtos.request.CarritoQuantityRequest;
import org.handel.incheki.dtos.response.CarritoResponse;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.service.CarritoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/carrito")
@RequiredArgsConstructor
public class CarritoController {
    private final CarritoService carritoService;

    @GetMapping
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<CarritoResponse> get(Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.ok(carritoService.get(usuario.getId()));
    }

    @PostMapping("/items")
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<CarritoResponse> addItem(
            @Valid @RequestBody CarritoItemRequest request,
            Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(carritoService.addItem(usuario.getId(), request));
    }

    @PatchMapping("/items/{productoId}")
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<CarritoResponse> setQuantity(
            @PathVariable Long productoId,
            @Valid @RequestBody CarritoQuantityRequest request,
            Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.ok(
                carritoService.setQuantity(usuario.getId(), productoId, request.getCantidad()));
    }

    @DeleteMapping("/items/{productoId}")
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<CarritoResponse> removeItem(
            @PathVariable Long productoId,
            Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.ok(carritoService.removeItem(usuario.getId(), productoId));
    }

    @DeleteMapping
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<Void> clear(Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        carritoService.clear(usuario.getId());
        return ResponseEntity.noContent().build();
    }

    private UsuarioSession requireCliente(Authentication authentication) {
        if (authentication != null
                && authentication.getPrincipal() instanceof UsuarioSession usuario
                && usuario.getRol() == Rol.CLIENTE) {
            return usuario;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión como comprador.");
    }
}
