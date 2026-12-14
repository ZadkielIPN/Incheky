package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.config.JwtProperties;
import org.handel.incheki.model.RefreshToken;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.RefreshTokenRepository;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.RefreshTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final JwtProperties jwtProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    @Transactional
    public String issue(Usuario usuario) {
        String rawToken = createRawToken();
        RefreshToken token = RefreshToken.builder()
                .tokenHash(hash(rawToken))
                .familyId(UUID.randomUUID().toString())
                .usuario(usuario)
                .revoked(false)
                .expiresAt(Instant.now().plus(jwtProperties.getRefreshTokenDays(), ChronoUnit.DAYS))
                .createdAt(Instant.now())
                .build();
        refreshTokenRepository.save(token);
        return rawToken;
    }

    @Override
    @Transactional
    public RefreshResult rotate(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token requerido");
        }

        String hash = hash(rawRefreshToken);
        RefreshToken current = refreshTokenRepository.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido"));
        Instant now = Instant.now();

        if (current.isRevoked()) {
            refreshTokenRepository.revokeFamily(current.getFamilyId(), now);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Reutilización de refresh token detectada");
        }
        if (current.getExpiresAt().isBefore(now)) {
            current.setRevoked(true);
            current.setRevokedAt(now);
            refreshTokenRepository.revokeFamily(current.getFamilyId(), now);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expirado");
        }

        Usuario usuario = usuarioRepository.findById(current.getUsuario().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no disponible"));
        if (!usuario.isActivo()) {
            refreshTokenRepository.revokeFamily(current.getFamilyId(), now);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario inactivo");
        }
        if (usuario instanceof org.handel.incheki.model.Cliente cliente && !cliente.isEmailVerificado()) {
            refreshTokenRepository.revokeFamily(current.getFamilyId(), now);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El correo de la cuenta no está verificado");
        }

        current.setRevoked(true);
        current.setRevokedAt(now);

        String replacement = createRawToken();
        RefreshToken next = RefreshToken.builder()
                .tokenHash(hash(replacement))
                .familyId(current.getFamilyId())
                .usuario(usuario)
                .revoked(false)
                .expiresAt(current.getExpiresAt())
                .createdAt(now)
                .build();
        refreshTokenRepository.save(next);
        return new RefreshResult(usuario, replacement);
    }

    @Override
    @Transactional
    public void revoke(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(hash(rawRefreshToken)).ifPresent(token -> {
            refreshTokenRepository.revokeFamily(
                    token.getFamilyId(),
                    Instant.now()
            );
        });
    }

    @Override
    @Transactional
    public void revokeAllForUser(Long usuarioId) {
        refreshTokenRepository.revokeAllForUser(usuarioId, Instant.now());
    }

    private String createRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo proteger el refresh token", ex);
        }
    }
}
