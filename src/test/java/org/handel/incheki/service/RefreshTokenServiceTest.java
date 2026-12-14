package org.handel.incheki.service;

import org.handel.incheki.config.JwtProperties;
import org.handel.incheki.model.Administrador;
import org.handel.incheki.model.RefreshToken;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.repository.RefreshTokenRepository;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.impl.RefreshTokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RefreshTokenServiceTest {

    @Test
    void issuePersisteSoloHashYEntregaTokenOpaco() {
        RefreshTokenRepository refreshRepository = mock(RefreshTokenRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        JwtProperties properties = new JwtProperties();
        properties.setRefreshTokenDays(30);

        Administrador usuario = Administrador.builder()
                .id(7L)
                .rol(Rol.ADMINISTRADOR)
                .activo(true)
                .build();

        RefreshTokenServiceImpl service =
                new RefreshTokenServiceImpl(refreshRepository, usuarioRepository, properties);
        String raw = service.issue(usuario);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshRepository).save(captor.capture());
        RefreshToken persisted = captor.getValue();

        assertNotNull(raw);
        assertFalse(persisted.getTokenHash().equals(raw));
        assertEquals(64, persisted.getTokenHash().length());
        assertEquals(usuario, persisted.getUsuario());
    }

    @Test
    void reutilizacionDeTokenRevocadoInvalidaLaFamilia() {
        RefreshTokenRepository refreshRepository = mock(RefreshTokenRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        JwtProperties properties = new JwtProperties();
        properties.setRefreshTokenDays(30);

        RefreshToken revoked = RefreshToken.builder()
                .familyId("family-1")
                .revoked(true)
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        when(refreshRepository.findByTokenHashForUpdate(any()))
                .thenReturn(Optional.of(revoked));

        RefreshTokenServiceImpl service =
                new RefreshTokenServiceImpl(refreshRepository, usuarioRepository, properties);

        assertThrows(ResponseStatusException.class,
                () -> service.rotate("raw-token"));
        verify(refreshRepository).revokeFamily(any(), any());
    }
}
