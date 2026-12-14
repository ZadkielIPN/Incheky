package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.request.AccountEmailRequest;
import org.handel.incheki.dtos.request.AccountTokenRequest;
import org.handel.incheki.dtos.request.ClienteCreateRequest;
import org.handel.incheki.dtos.request.LoginRequest;
import org.handel.incheki.dtos.request.LoginNfcRequest;
import org.handel.incheki.dtos.request.PasswordResetRequest;
import org.handel.incheki.dtos.request.UsuarioProfileRequest;
import org.handel.incheki.dtos.response.AccountMessageResponse;
import org.handel.incheki.dtos.response.UsuarioResponse;
import org.handel.incheki.config.AccountSecurityProperties;
import org.handel.incheki.config.RefreshCookieProperties;
import org.handel.incheki.config.JwtProperties;
import org.handel.incheki.exceptions.EmailDuplicadoException;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.AccountLifecycleService;
import org.handel.incheki.service.AccountRateLimitService;
import org.handel.incheki.service.JwtTokenService;
import org.handel.incheki.service.RefreshTokenService;
import org.handel.incheki.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UsuarioService usuarioService;
    private final AccountLifecycleService accountLifecycleService;
    private final AccountRateLimitService accountRateLimitService;
    private final UsuarioRepository usuarioRepository;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshCookieProperties refreshCookieProperties;
    private final JwtProperties jwtProperties;
    private final AccountSecurityProperties accountSecurityProperties;

    @Operation(summary = "Iniciar sesión con correo y contraseña", security = {})
    @PostMapping("/login")
    public ResponseEntity<UsuarioSession> login(@Valid @RequestBody LoginRequest loginDto,
                                                HttpSession session,
                                                HttpServletRequest request) {
        String email = normalizarEmail(loginDto.getEmail());
        Duration window = Duration.ofMinutes(15);
        accountRateLimitService.assertAllowed("login-ip", "ip:" + request.getRemoteAddr(),
                request.getRemoteAddr(), accountSecurityProperties.getLoginAttemptsPerIp(), window);
        accountRateLimitService.assertAllowed("login", email, request.getRemoteAddr(),
                accountSecurityProperties.getLoginAttempts(), window);
        UsuarioSession usuario;
        try {
            usuario = usuarioService.login(email, loginDto.getContrasena());
        } catch (ResourcesNotFoundException ex) {
            accountRateLimitService.recordFailure("login", email, request.getRemoteAddr(),
                    accountSecurityProperties.getLoginAttempts(), window);
            accountRateLimitService.recordFailure("login-ip", "ip:" + request.getRemoteAddr(),
                    request.getRemoteAddr(), accountSecurityProperties.getLoginAttemptsPerIp(), window);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email o contraseña incorrectos");
        }
        session.setAttribute("usuarioLogueado", usuario);
        Usuario persisted = requireUser(usuario.getId());
        UsuarioSession response = jwtTokenService.issueSession(persisted);
        String refreshToken = refreshTokenService.issue(persisted);
        session.setAttribute("usuarioLogueado", response);
        session.setAttribute("credentialVersion", persisted.getCredentialVersion());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(refreshToken).toString())
                .body(response);
    }

    @Operation(summary = "Iniciar sesión mediante tarjeta NFC", security = {})
    @PostMapping("/login/nfc")
    public ResponseEntity<UsuarioSession> loginNfc(
            @Valid @RequestBody LoginNfcRequest request,
            HttpSession session,
            HttpServletRequest servletRequest) {
        String uidNfc = request.getUidNfc().trim();
        Duration window = Duration.ofMinutes(15);
        accountRateLimitService.assertAllowed("login-ip", "ip:" + servletRequest.getRemoteAddr(),
                servletRequest.getRemoteAddr(), accountSecurityProperties.getLoginAttemptsPerIp(), window);
        accountRateLimitService.assertAllowed("login-nfc", uidNfc, servletRequest.getRemoteAddr(),
                accountSecurityProperties.getLoginAttempts(), window);
        UsuarioSession usuario;
        try {
            usuario = usuarioService.loginNfc(uidNfc);
        } catch (ResourcesNotFoundException ex) {
            accountRateLimitService.recordFailure("login-nfc", uidNfc, servletRequest.getRemoteAddr(),
                    accountSecurityProperties.getLoginAttempts(), window);
            accountRateLimitService.recordFailure("login-ip", "ip:" + servletRequest.getRemoteAddr(),
                    servletRequest.getRemoteAddr(), accountSecurityProperties.getLoginAttemptsPerIp(), window);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
        }
        session.setAttribute("usuarioLogueado", usuario);
        Usuario persisted = requireUser(usuario.getId());
        UsuarioSession response = jwtTokenService.issueSession(persisted);
        String refreshToken = refreshTokenService.issue(persisted);
        session.setAttribute("usuarioLogueado", response);
        session.setAttribute("credentialVersion", persisted.getCredentialVersion());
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

    @Operation(summary = "Registrar una cuenta de comprador y enviar instrucciones de verificación", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Solicitud aceptada; la respuesta no confirma si el correo ya existía"),
            @ApiResponse(responseCode = "400", description = "Datos de registro no válidos"),
            @ApiResponse(responseCode = "429", description = "Se excedió el límite de solicitudes")
    })
    @PostMapping("/register")
    public ResponseEntity<AccountMessageResponse> register(
            @Valid @RequestBody ClienteCreateRequest request,
            HttpServletRequest servletRequest) {
        accountRateLimitService.consume("registration", "ip:" + servletRequest.getRemoteAddr(),
                servletRequest.getRemoteAddr(), accountSecurityProperties.getRegistrationAttempts(),
                Duration.ofHours(1));
        try {
            accountLifecycleService.register(request);
        } catch (EmailDuplicadoException ignored) {
            // Return the same response for new and existing addresses.
        }
        return ResponseEntity.accepted().body(new AccountMessageResponse(
                "Si los datos permiten crear la cuenta, recibirás instrucciones por correo."));
    }

    @Operation(summary = "Verificar el correo de una cuenta", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Correo verificado"),
            @ApiResponse(responseCode = "400", description = "Enlace inválido, usado o expirado"),
            @ApiResponse(responseCode = "429", description = "Se excedió el límite de solicitudes")
    })
    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody AccountTokenRequest request,
                                            HttpServletRequest servletRequest) {
        accountRateLimitService.consume("verify-email-token", "ip:" + servletRequest.getRemoteAddr(),
                servletRequest.getRemoteAddr(), accountSecurityProperties.getVerificationRequestsPerIp(),
                Duration.ofHours(1));
        accountLifecycleService.verifyEmail(request.getToken());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Solicitar o reenviar la verificación de correo", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Respuesta genérica para evitar enumerar cuentas"),
            @ApiResponse(responseCode = "400", description = "Correo no válido"),
            @ApiResponse(responseCode = "429", description = "Se excedió el límite de solicitudes")
    })
    @PostMapping("/verify-email/resend")
    public ResponseEntity<AccountMessageResponse> resendVerification(
            @Valid @RequestBody AccountEmailRequest request,
            HttpServletRequest servletRequest) {
        String email = normalizarEmail(request.getEmail());
        String clientIp = servletRequest.getRemoteAddr();
        accountRateLimitService.consume("email-verification", email, clientIp,
                accountSecurityProperties.getVerificationRequests(), Duration.ofHours(1));
        accountRateLimitService.consume("email-verification-ip", "ip:" + clientIp, clientIp,
                accountSecurityProperties.getVerificationRequestsPerIp(), Duration.ofHours(1));
        accountLifecycleService.requestEmailVerification(email);
        return ResponseEntity.accepted().body(new AccountMessageResponse(
                "Si la cuenta requiere verificación, recibirás instrucciones por correo."));
    }

    @Operation(summary = "Solicitar un enlace de restablecimiento de contraseña", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Respuesta genérica para evitar enumerar cuentas"),
            @ApiResponse(responseCode = "400", description = "Correo no válido"),
            @ApiResponse(responseCode = "429", description = "Se excedió el límite de solicitudes")
    })
    @PostMapping("/password-reset/request")
    public ResponseEntity<AccountMessageResponse> requestPasswordReset(
            @Valid @RequestBody AccountEmailRequest request,
            HttpServletRequest servletRequest) {
        String email = normalizarEmail(request.getEmail());
        String clientIp = servletRequest.getRemoteAddr();
        accountRateLimitService.consume("password-reset", email, clientIp,
                accountSecurityProperties.getPasswordResetRequests(), Duration.ofHours(1));
        accountRateLimitService.consume("password-reset-ip", "ip:" + clientIp, clientIp,
                accountSecurityProperties.getPasswordResetRequestsPerIp(), Duration.ofHours(1));
        accountLifecycleService.requestPasswordReset(email);
        return ResponseEntity.accepted().body(new AccountMessageResponse(
                "Si existe una cuenta que pueda restablecerse, recibirás instrucciones por correo."));
    }

    @Operation(summary = "Restablecer la contraseña mediante un enlace válido", security = {})
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Contraseña restablecida y sesiones anteriores invalidadas"),
            @ApiResponse(responseCode = "400", description = "Enlace inválido, usado o expirado, o contraseña no válida"),
            @ApiResponse(responseCode = "429", description = "Se excedió el límite de solicitudes")
    })
    @PostMapping("/password-reset/confirm")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody PasswordResetRequest request,
                                              HttpServletRequest servletRequest) {
        accountRateLimitService.consume("password-reset-confirm", "ip:" + servletRequest.getRemoteAddr(),
                servletRequest.getRemoteAddr(), accountSecurityProperties.getPasswordResetRequestsPerIp(),
                Duration.ofHours(1));
        accountLifecycleService.resetPassword(request.getToken(), request.getContrasena());
        return ResponseEntity.noContent().build();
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
        boolean credentialsChanged = !normalizarEmail(request.getEmail())
                .equalsIgnoreCase(usuario.getEmail())
                || (request.getContrasena() != null && !request.getContrasena().isBlank());
        if (credentialsChanged) {
            session.invalidate();
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                    .body(response);
        }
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
    @Operation(summary = "Rotar el refresh token y emitir un nuevo access token", security = {})
    public ResponseEntity<UsuarioSession> refresh(
            @CookieValue(name = "${security.refresh-cookie.name:incheky_refresh}", required = false) String refreshToken,
            HttpSession session) {
        RefreshTokenService.RefreshResult rotated = refreshTokenService.rotate(refreshToken);
        UsuarioSession response = jwtTokenService.issueSession(rotated.usuario());
        session.setAttribute("usuarioLogueado", response);
        session.setAttribute("credentialVersion", rotated.usuario().getCredentialVersion());
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, refreshCookie(rotated.rawRefreshToken()).toString())
            .body(response);
    }

    @GetMapping("/csrf")
    @Operation(summary = "Obtener el token CSRF para solicitudes protegidas por cookie", security = {})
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

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}