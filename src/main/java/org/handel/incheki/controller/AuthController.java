package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.request.ClienteCreateRequest;
import org.handel.incheki.dtos.request.LoginRequest;
import org.handel.incheki.dtos.request.LoginNfcRequest;
import org.handel.incheki.dtos.request.UsuarioProfileRequest;
import org.handel.incheki.dtos.response.UsuarioResponse;
import org.handel.incheki.service.ClienteService;
import org.handel.incheki.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UsuarioService usuarioService;
    private final ClienteService clienteService;

        @Operation(summary = "Iniciar sesión con correo y contraseña", security = {})
        @Operation(summary = "Iniciar sesión con correo y contraseña", security = {})
    @PostMapping("/login")
    public ResponseEntity<UsuarioSession> login(@Valid @RequestBody LoginRequest loginDto,
                                                        HttpSession session) {
        UsuarioSession usuario = usuarioService.login(loginDto.getEmail(), loginDto.getContrasena());

        session.setAttribute("usuarioLogueado", usuario);

        return ResponseEntity.ok(usuario);
    }

        @Operation(summary = "Iniciar sesión mediante tarjeta NFC", security = {})
        @Operation(summary = "Iniciar sesión mediante tarjeta NFC", security = {})
    @PostMapping("/login/nfc")
    public ResponseEntity<UsuarioSession> loginNfc(
            @Valid @RequestBody LoginNfcRequest request,
            HttpSession session) {
        UsuarioSession usuario = usuarioService.loginNfc(request.getUidNfc());
        session.setAttribute("usuarioLogueado", usuario);
        return ResponseEntity.ok(usuario);
    }

        @Operation(summary = "Cerrar la sesión HTTP actual", security = @SecurityRequirement(name = "SessionCookie"))
        @Operation(summary = "Cerrar la sesión HTTP actual", security = @SecurityRequirement(name = "SessionCookie"))
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.noContent().build();
    }

        @Operation(summary = "Registrar un cliente e iniciar su sesión", security = {})
        @Operation(summary = "Registrar un cliente e iniciar su sesión", security = {})
    @PostMapping("/register")
    public ResponseEntity<UsuarioSession> register(
            @Valid @RequestBody ClienteCreateRequest request,
            HttpSession session) {
        clienteService.create(request);
        UsuarioSession usuario = usuarioService.login(request.getEmail(), request.getContrasena());
        session.setAttribute("usuarioLogueado", usuario);
        return ResponseEntity.ok(usuario);
    }

        @Operation(summary = "Consultar el perfil del usuario autenticado", security = @SecurityRequirement(name = "SessionCookie"))
        @Operation(summary = "Consultar el perfil del usuario autenticado", security = @SecurityRequirement(name = "SessionCookie))
    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> currentUser(HttpSession session) {
        UsuarioSession usuario = requireSession(session);
        return ResponseEntity.ok(usuarioService.findById(usuario.getId()));
    }

        @Operation(summary = "Actualizar el perfil del usuario autenticado", security = @SecurityRequirement(name = "SessionCookie"))
        @Operation(summary = "Actualizar el perfil del usuario autenticado", security = @SecurityRequirement(name = "SessionCookie))
    @PutMapping("/me")
    public ResponseEntity<UsuarioResponse> updateCurrentUser(
            @Valid @RequestBody UsuarioProfileRequest request,
            HttpSession session) {
        UsuarioSession usuario = requireSession(session);
        UsuarioResponse response = usuarioService.updateProfile(usuario.getId(), request);
        session.setAttribute("usuarioLogueado", new UsuarioSession(
                response.getId(),
                response.getNombre(),
                response.getApellido(),
                response.getEmail(),
                null,
                response.getRol()
        ));
        return ResponseEntity.ok(response);
    }

    private UsuarioSession requireSession(HttpSession session) {
        Object value = session.getAttribute("usuarioLogueado");
        if (!(value instanceof UsuarioSession usuario)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesión");
        }
        return usuario;
    }
}