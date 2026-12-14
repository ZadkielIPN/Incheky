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
import org.handel.incheki.config.RefreshCookieProperties;
import org.handel.incheki.config.JwtProperties;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.ClienteService;
import org.handel.incheki.service.JwtTokenService;
import org.handel.incheki.service.RefreshTokenService;
import org.handel.incheki.service.UsuarioService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UsuarioService usuarioService;
    private final ClienteService clienteService;
    private final UsuarioRepository usuarioRepository;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshCookieProperties refreshCookieProperties;
    private final JwtProperties jwtProperties;

    @Operation(summary = "Iniciar sesión con correo y contraseña", security = {})
    @PostMapping("/login")
    public ResponseEntity<UsuarioSession> login(@Valid @RequestBody LoginRequest loginDto,
                                                        HttpSession session) {
        UsuarioSession usuario = usuarioService.login(loginDto.getEmail(), loginDto.getContrasena());
        session.setAttribute("usuarioLogueado", usuario);
        Usuario persisted = requireUser(usuario.getId());
        UsuarioSession response = jwtTokenService.issueSession(persisted);
        String refreshToken = refreshTokenService.issue(persisted);
        session.setAttribute("usuarioLogueado", response);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(refreshToken).toString())
                .body(response);
    }

    @Operation(summary = "Iniciar sesión mediante tarjeta NFC", security = {})
    @PostMapping("/login/nfc")
    public ResponseEntity<UsuarioSession> loginNfc(
            @Valid @RequestBody LoginNfcRequest request,
            HttpSession session) {
        UsuarioSession usuario = usuarioService.loginNfc(request.getUidNfc());
        session.setAttribute("usuarioLogueado", usuario);
        Usuario persisted = requireUser(usuario.getId());
        UsuarioSession response = jwtTokenService.issueSession(persisted);
        String refreshToken = refreshTokenService.issue(persisted);
        session.setAttribute("usuarioLogueado", response);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(refreshToken).toString())
                .body(response);
    }

    @Operation(summary = "Cerrar la sesión HTTP actual", security = @SecurityRequirement(name = "SessionCookie"))
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = "${security.refresh-cookie.name:incheky_refresh}", required = false) String refreshToken,
                                       HttpSession session) {
        refreshTokenService.revoke(refreshToken);
        session.invalidate();
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .build();
    }

    @Operation(summary = "Registrar un cliente e iniciar su sesión", security = {})
    @PostMapping("/register")
    public ResponseEntity<UsuarioSession> register(
            @Valid @RequestBody ClienteCreateRequest request,
            HttpSession session) {
        clienteService.create(request);
        UsuarioSession usuario = usuarioService.login(request.getEmail(), request.getContrasena());
        session.setAttribute("usuarioLogueado", usuario);
        Usuario persisted = requireUser(usuario.getId());
        UsuarioSession response = jwtTokenService.issueSession(persisted);
        String refreshToken = refreshTokenService.issue(persisted);
        session.setAttribute("usuarioLogueado", response);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(refreshToken).toString())
                .body(response);
    }

    @Operation(summary = "Consultar el perfil del usuario autenticado", security = @SecurityRequirement(name = "SessionCookie"))
    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> currentUser(HttpSession session,
                                                       Authentication authentication) {
        UsuarioSession usuario = requirePrincipal(session, authentication);
        return ResponseEntity.ok(usuarioService.findById(usuario.getId()));
    }

    @Operation(summary = "Actualizar el perfil del usuario autenticado", security = @SecurityRequirement(name = "SessionCookie"))
    @PutMapping("/me")
    public ResponseEntity<UsuarioResponse> updateCurrentUser(
            @Valid @RequestBody UsuarioProfileRequest request,
            HttpSession session,
            Authentication authentication) {
        UsuarioSession usuario = requirePrincipal(session, authentication);
        UsuarioResponse response = usuarioService.updateProfile(usuario.getId(), request);
        UsuarioSession updated = new UsuarioSession(
                response.getId(),
                response.getNombre(),
                response.getApellido(),
                response.getEmail(),
                null,
                response.getRol()
        );
        session.setAttribute("usuarioLogueado", updated);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<UsuarioSession> refresh(
            @CookieValue(name = "${security.refresh-cookie.name:incheky_refresh}", required = false) String refreshToken,
            HttpSession session) {
        RefreshTokenService.RefreshResult rotated = refreshTokenService.rotate(refreshToken);
        UsuarioSession response = jwtTokenService.issueSession(rotated.usuario());
        session.setAttribute("usuarioLogueado", response);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(rotated.rawRefreshToken()).toString())
                .body(response);
    }

    @GetMapping("/csrf")
    public ResponseEntity<CsrfToken> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok(csrfToken);
    }

    private UsuarioSession requirePrincipal(HttpSession session, Authentication authentication) {
        if (authentication != null
                && authentication.getPrincipal() instanceof UsuarioSession principal) {
            return principal;
        }
        Object value = session.getAttribute("usuarioLogueado");
        if (!(value instanceof UsuarioSession usuario)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "Debes iniciar sesión");
        }
        return usuario;
    }

    private Usuario requireUser(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED, "Usuario no disponible"));
    }

    private ResponseCookie refreshCookie(String rawToken) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie
                .from(refreshCookieProperties.getName(), rawToken)
                .httpOnly(true)
                .secure(refreshCookieProperties.isSecure())
                .sameSite(refreshCookieProperties.getSameSite())
                .path("/api/auth")
                .maxAge(java.time.Duration.ofDays(jwtProperties.getRefreshTokenDays()));
        return builder.build();
    }

    private ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from(refreshCookieProperties.getName(), "")
                .httpOnly(true)
                .secure(refreshCookieProperties.isSecure())
                .sameSite(refreshCookieProperties.getSameSite())
                .path("/api/auth")
                .maxAge(0)
                .build();
    }
}