package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.response.PedidoResponse;
import org.handel.incheki.dtos.response.CheckoutSessionResponse;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.service.PedidoService;
import org.handel.incheki.service.impl.StripeCheckoutService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
public class PedidoController {
    private final PedidoService pedidoService;
    private final StripeCheckoutService stripeCheckoutService;

    @PostMapping("/confirmar")
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<PedidoResponse> confirmar(
            @RequestHeader("Idempotency-Key") String confirmacionKey,
            Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pedidoService.confirmar(usuario.getId(), confirmacionKey));
    }

    @PostMapping("/{id}/checkout-session")
    @SecurityRequirement(name = "SessionCookie")
    @io.swagger.v3.oas.annotations.Operation(
            summary = "Crear o recuperar la sesión de pago alojada para un pedido")
    public ResponseEntity<CheckoutSessionResponse> crearCheckout(
            @PathVariable Long id,
            Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.ok(stripeCheckoutService.crearCheckout(usuario.getId(), id));
    }

    @GetMapping
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<List<PedidoResponse>> getAll(Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.ok(pedidoService.findByCliente(usuario.getId()));
    }

    @GetMapping("/{id}")
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<PedidoResponse> getById(
            @PathVariable Long id,
            Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.ok(pedidoService.findById(usuario.getId(), id));
    }

    @PostMapping("/{id}/cancelar")
    @SecurityRequirement(name = "SessionCookie")
    public ResponseEntity<PedidoResponse> cancelar(
            @PathVariable Long id,
            Authentication authentication) {
        UsuarioSession usuario = requireCliente(authentication);
        return ResponseEntity.ok(stripeCheckoutService.cancelarPedido(usuario.getId(), id));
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
