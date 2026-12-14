package org.handel.incheki.service;

import org.handel.incheki.dtos.request.ClienteCreateRequest;
import org.handel.incheki.dtos.request.ClienteUpdateRequest;
import org.handel.incheki.dtos.response.ClienteResponse;
import org.handel.incheki.enums.AccountActionPurpose;
import org.handel.incheki.model.Cliente;
import org.handel.incheki.mappers.ClienteMapper;
import org.handel.incheki.repository.ClienteRepository;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.impl.ClienteServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClienteAccountLifecycleTest {
    private ClienteRepository clienteRepository;
    private ClienteMapper clienteMapper;
    private UsuarioRepository usuarioRepository;
    private AccountActionTokenService actionTokenService;
    private RefreshTokenService refreshTokenService;
    private PasswordEncoder passwordEncoder;
    private ClienteServiceImpl service;

    @BeforeEach
    void setUp() {
        clienteRepository = mock(ClienteRepository.class);
        clienteMapper = mock(ClienteMapper.class);
        usuarioRepository = mock(UsuarioRepository.class);
        actionTokenService = mock(AccountActionTokenService.class);
        refreshTokenService = mock(RefreshTokenService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new ClienteServiceImpl(
                clienteRepository,
                clienteMapper,
                usuarioRepository,
                mock(UsuarioEstadoService.class),
                passwordEncoder,
                actionTokenService,
                refreshTokenService);
    }

    @Test
    void createsBuyerAsUnverifiedAndIssuesEmailVerification() {
        ClienteCreateRequest request = new ClienteCreateRequest();
        request.setEmail("Buyer@Example.com");
        request.setContrasena("new-password");
        Cliente cliente = Cliente.builder().id(10L).emailVerificado(true).build();
        when(usuarioRepository.findByEmailIgnoreCase("buyer@example.com")).thenReturn(Optional.empty());
        when(clienteMapper.toEntity(request)).thenReturn(cliente);
        when(passwordEncoder.encode("new-password")).thenReturn("password-hash");
        when(clienteRepository.save(cliente)).thenReturn(cliente);
        when(clienteMapper.toResponse(cliente)).thenReturn(new ClienteResponse());

        service.create(request);

        assertFalse(cliente.isEmailVerificado());
        verify(actionTokenService).issue(cliente, AccountActionPurpose.EMAIL_VERIFICATION);
    }

    @Test
    void adminChangesToBuyerEmailRequireVerificationAndRevokeCredentials() {
        Cliente cliente = Cliente.builder()
                .id(10L)
                .email("old@example.com")
                .activo(true)
                .emailVerificado(true)
                .credentialVersion(2)
                .build();
        ClienteUpdateRequest request = new ClienteUpdateRequest();
        request.setEmail(" New@Example.com ");
        when(clienteRepository.findById(10L)).thenReturn(Optional.of(cliente));
        when(usuarioRepository.findByEmailIgnoreCase("new@example.com")).thenReturn(Optional.empty());
        when(clienteRepository.save(cliente)).thenReturn(cliente);
        when(clienteMapper.toResponse(cliente)).thenReturn(new ClienteResponse());

        service.update(10L, request);

        assertEquals("new@example.com", cliente.getEmail());
        assertFalse(cliente.isEmailVerificado());
        assertEquals(3, cliente.getCredentialVersion());
        verify(actionTokenService).issue(cliente, AccountActionPurpose.EMAIL_VERIFICATION);
        verify(refreshTokenService).revokeAllForUser(10L);
    }
}
