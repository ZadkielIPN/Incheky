package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.config.AccountSecurityProperties;
import org.handel.incheki.enums.AccountActionPurpose;
import org.handel.incheki.model.AccountActionToken;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.AccountActionTokenRepository;
import org.handel.incheki.service.AccountActionTokenService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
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

@Service
@RequiredArgsConstructor
public class AccountActionTokenServiceImpl implements AccountActionTokenService {
    private final AccountActionTokenRepository tokenRepository;
    private final AccountSecurityProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    @Transactional
    public void issue(Usuario usuario, AccountActionPurpose purpose) {
        Instant now = Instant.now();
        tokenRepository.revokeUnusedForUser(usuario.getId(), purpose, now);
        String rawToken = createToken();
        Instant expiresAt = purpose == AccountActionPurpose.EMAIL_VERIFICATION
                ? now.plus(properties.getVerificationTokenHours(), ChronoUnit.HOURS)
                : now.plus(properties.getPasswordResetTokenMinutes(), ChronoUnit.MINUTES);

        tokenRepository.save(AccountActionToken.builder()
                .tokenHash(hash(rawToken))
                .purpose(purpose)
                .usuario(usuario)
                .createdAt(now)
                .expiresAt(expiresAt)
                .build());
        eventPublisher.publishEvent(new AccountActionEmailRequested(
                usuario.getEmail(),
                usuario.getNombre(),
                rawToken,
                purpose));
    }

    @Override
    @Transactional
    public Usuario consume(String rawToken, AccountActionPurpose purpose) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > 128) {
            throw invalidToken();
        }

        AccountActionToken token = tokenRepository.findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(this::invalidToken);
        Instant now = Instant.now();
        if (token.getPurpose() != purpose
                || token.getConsumedAt() != null
                || token.getRevokedAt() != null
                || !token.getExpiresAt().isAfter(now)
                || !token.getUsuario().isActivo()) {
            throw invalidToken();
        }

        token.setConsumedAt(now);
        return token.getUsuario();
    }

    @Scheduled(fixedDelayString = "${security.account.token-cleanup-ms:86400000}")
    @Transactional
    public void removeExpiredTokens() {
        tokenRepository.deleteExpiredBefore(Instant.now());
    }

    private String createToken() {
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
            throw new IllegalStateException("No se pudo proteger el token de cuenta", ex);
        }
    }

    private ResponseStatusException invalidToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace no es válido o expiró.");
    }
}
