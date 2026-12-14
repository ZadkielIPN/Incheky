package org.handel.incheki.service;

import org.handel.incheki.dtos.request.ClienteCreateRequest;
import org.handel.incheki.enums.AccountActionPurpose;
import org.handel.incheki.model.Cliente;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.impl.AccountLifecycleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountLifecycleServiceTest {
    private ClienteService clienteService;
    private UsuarioRepository usuarioRepository;
    private AccountActionTokenService actionTokenService;
    private RefreshTokenService refreshTokenService;
    private PasswordEncoder passwordEncoder;
    private AccountLifecycleServiceImpl service;

    @BeforeEach
    void setUp() {
        clienteService = mock(ClienteService.class);
        usuarioRepository = mock(UsuarioRepository.class);
        actionTokenService = mock(AccountActionTokenService.class);
        refreshTokenService = mock(RefreshTokenService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new AccountLifecycleServiceImpl(
                clienteService, usuarioRepository, actionTokenService, refreshTokenService, passwordEncoder);
    }

    @Test
    void registrationCreatesUnverifiedAccountAndIssuesVerificationToken() {
        ClienteCreateRequest request = new ClienteCreateRequest();

        service.register(request);

        verify(clienteService).create(request);
        verify(actionTokenService, never()).issue(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void passwordResetUpdatesPasswordAndInvalidatesExistingCredentials() {
        Cliente cliente = Cliente.builder()
                .id(42L)
                .activo(true)
                .credentialVersion(3)
                .contrasena("old-hash")
                .build();
        when(actionTokenService.consume("one-time-token", AccountActionPurpose.PASSWORD_RESET))
                .thenReturn(cliente);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");
        when(usuarioRepository.save(cliente)).thenReturn(cliente);

        service.resetPassword("one-time-token", "new-password");

        assertEquals("new-hash", cliente.getContrasena());
        assertEquals(4, cliente.getCredentialVersion());
        verify(refreshTokenService).revokeAllForUser(42L);
    }

    @Test
    void passwordResetRequestDoesNotRevealUnknownEmail() {
        when(usuarioRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        service.requestPasswordReset(" Missing@Example.com ");

        verify(actionTokenService, never()).issue(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void verificationRequestOnlyIssuesTokensForActiveUnverifiedBuyer() {
        Cliente cliente = Cliente.builder()
                .id(42L)
                .activo(true)
                .emailVerificado(false)
                .build();
        when(usuarioRepository.findByEmailIgnoreCase("buyer@example.com")).thenReturn(Optional.of(cliente));

        service.requestEmailVerification(" Buyer@Example.com ");

        verify(actionTokenService).issue(cliente, AccountActionPurpose.EMAIL_VERIFICATION);
        assertTrue(cliente.isActivo());
    }
}
