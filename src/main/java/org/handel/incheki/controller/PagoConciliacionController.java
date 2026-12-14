package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.response.PagoConciliacionResponse;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.service.impl.PagoPedidoPersistenceService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/pagos")
@RequiredArgsConstructor
public class PagoConciliacionController {
    private final PagoPedidoPersistenceService pagoService;

    @GetMapping("/conciliacion")
    @Operation(summary = "Consultar pagos que requieren conciliación")
    public List<PagoConciliacionResponse> getPagosPorConciliar(Authentication authentication) {
        if (authentication == null
                || !(authentication.getPrincipal() instanceof UsuarioSession usuario)
                || usuario.getRol() != Rol.ADMINISTRADOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No tienes permisos para consultar pagos por conciliar.");
        }
        return pagoService.buscarPagosQueRequierenConciliacion();
    }
}
