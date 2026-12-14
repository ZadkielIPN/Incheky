package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.ClienteCreateRequest;
import org.handel.incheki.enums.AccountActionPurpose;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.model.Cliente;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.AccountActionTokenService;
import org.handel.incheki.service.AccountLifecycleService;
import org.handel.incheki.service.ClienteService;
import org.handel.incheki.service.RefreshTokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AccountLifecycleServiceImpl implements AccountLifecycleService {
    private final ClienteService clienteService;
    private final UsuarioRepository usuarioRepository;
    private final AccountActionTokenService actionTokenService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void register(ClienteCreateRequest request) {
        clienteService.create(request);
    }

    @Override
    @Transactional
    public void requestEmailVerification(String email) {
        findClient(email)
                .filter(Cliente::isActivo)
                .filter(cliente -> !cliente.isEmailVerificado())
                .ifPresent(cliente -> actionTokenService.issue(cliente, AccountActionPurpose.EMAIL_VERIFICATION));
    }

    @Override
    @Transactional
    public void verifyEmail(String token) {
        Usuario usuario = actionTokenService.consume(token, AccountActionPurpose.EMAIL_VERIFICATION);
        if (!(usuario instanceof Cliente cliente)) {
            throw invalidActionToken();
        }
        cliente.setEmailVerificado(true);
        usuarioRepository.save(cliente);
    }

    @Override
    @Transactional
    public void requestPasswordReset(String email) {
        findClient(email)
                .filter(Cliente::isActivo)
                .filter(Cliente::isEmailVerificado)
                .ifPresent(cliente -> actionTokenService.issue(cliente, AccountActionPurpose.PASSWORD_RESET));
    }

    @Override
    @Transactional
    public void resetPassword(String token, String newPassword) {
        Usuario usuario = actionTokenService.consume(token, AccountActionPurpose.PASSWORD_RESET);
        if (!(usuario instanceof Cliente cliente)) {
            throw invalidActionToken();
        }
        cliente.setContrasena(passwordEncoder.encode(newPassword));
        cliente.setCredentialVersion(cliente.getCredentialVersion() + 1);
        usuarioRepository.save(cliente);
        refreshTokenService.revokeAllForUser(cliente.getId());
    }

    private java.util.Optional<Cliente> findClient(String email) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return usuarioRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(Cliente.class::isInstance)
                .map(Cliente.class::cast);
    }

    private ResponseStatusException invalidActionToken() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace no es válido o expiró.");
    }
}
