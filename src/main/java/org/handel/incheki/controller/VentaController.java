package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.VentaRequest;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.response.VentaResponse;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.service.PDFService;
import org.handel.incheki.service.VentaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/ventas")
@RequiredArgsConstructor
public class VentaController {
    private final VentaService ventaService;
    private final PDFService pdfService;

    @Operation(summary = "Consultar una venta por identificador", security = {})
    @GetMapping("/{id}")
    public ResponseEntity<VentaResponse> getVentaById(@PathVariable Long id) {
        VentaResponse response = ventaService.findById(id);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar ventas con filtros y paginación", security = {})
    @GetMapping
    public ResponseEntity<Page<VentaResponse>> getAllVentas(
            @RequestParam(required = false) String q,
            Pageable pageable) {
        Page<VentaResponse> response = q == null || q.isBlank()
                ? ventaService.findAll(pageable)
                : ventaService.findAll(q.trim(), pageable);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Consultar las compras del cliente autenticado", security = @SecurityRequirement(name = "SessionCookie"))
    @GetMapping("/mis-compras")
    public ResponseEntity<Page<VentaResponse>> getMyPurchases(
            Pageable pageable,
            Authentication authentication) {
        UsuarioSession usuario = requirePrincipal(authentication);
        if (usuario.getRol() != Rol.CLIENTE) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(ventaService.findByClienteId(usuario.getId(), pageable));
    }

    @Operation(summary = "Registrar una venta", security = @SecurityRequirement(name = "SessionCookie"))
    @PostMapping
    public ResponseEntity<VentaResponse> createVenta(
            @Valid @RequestBody VentaRequest request,
            Authentication authentication) {
        UsuarioSession usuario = requirePrincipal(authentication);
        if (usuario.getRol() != Rol.CAJERO && usuario.getRol() != Rol.ADMINISTRADOR) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        VentaResponse response = ventaService.create(request, usuario);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Actualizar una venta (operación no permitida)", security = {})
    @PutMapping("/{id}")
    public ResponseEntity<VentaResponse> updateVenta(@PathVariable Long id, @Valid @RequestBody VentaRequest request) {
        throw new ResponseStatusException(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Las ventas registradas no se pueden editar.");
    }

    @Operation(summary = "Eliminar una venta (operación no permitida)", security = {})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVenta(@PathVariable Long id) {
        throw new ResponseStatusException(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Las ventas registradas no se pueden eliminar.");
    }

    @Operation(summary = "Descargar el ticket PDF de una venta", security = @SecurityRequirement(name = "SessionCookie"))
    @GetMapping("/{id}/ticket")
    public ResponseEntity<byte[]> descargarTicketPdf(@PathVariable Long id,
                                                      Authentication authentication) {
        UsuarioSession usuario = requirePrincipal(authentication);

        VentaResponse venta = ventaService.findById(id);

        if (usuario.getRol() == Rol.CLIENTE && !usuario.getId().equals(venta.getClienteId())) {
            throw new ResourcesNotFoundException("Venta no encontrada.");
        }

        byte[] pdfBytes = pdfService.generarTicketPdf(venta);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "ticket_venta_" + id + ".pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    private UsuarioSession requirePrincipal(Authentication authentication) {
        if (authentication != null
                && authentication.getPrincipal() instanceof UsuarioSession usuario) {
            return usuario;
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
    }
}
