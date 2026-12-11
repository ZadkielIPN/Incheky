package org.handel.incheki.service;

import org.handel.incheki.enums.Rol;
import org.handel.incheki.model.Administrador;
import org.handel.incheki.model.Cliente;
import org.handel.incheki.repository.AdministradorRepository;
import org.handel.incheki.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UsuarioEstadoServiceTest {
    private UsuarioRepository usuarioRepository;
    private AdministradorRepository administradorRepository;
    private UsuarioEstadoService usuarioEstadoService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        administradorRepository = mock(AdministradorRepository.class);
        usuarioEstadoService = new UsuarioEstadoService(usuarioRepository, administradorRepository);
    }

    @Test
    void impideDesactivarAlUltimoAdministradorActivo() {
        Administrador admin = Administrador.builder()
                .rol(Rol.ADMINISTRADOR)
                .activo(true)
                .build();
        when(administradorRepository.findAllActivosForUpdate()).thenReturn(List.of(admin));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> usuarioEstadoService.cambiarEstado(admin, false));

        assertTrue(exception.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT));
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void desactivaAdministradorCuandoHayOtroActivo() {
        Administrador admin = Administrador.builder()
                .rol(Rol.ADMINISTRADOR)
                .activo(true)
                .build();
        Administrador otroAdmin = Administrador.builder()
                .rol(Rol.ADMINISTRADOR)
                .activo(true)
                .build();
        when(administradorRepository.findAllActivosForUpdate()).thenReturn(List.of(admin, otroAdmin));
        when(usuarioRepository.save(admin)).thenReturn(admin);

        assertSame(admin, usuarioEstadoService.cambiarEstado(admin, false));

        assertFalse(admin.isActivo());
        verify(administradorRepository).findAllActivosForUpdate();
        verify(usuarioRepository).save(admin);
    }

    @Test
    void permiteReactivarUsuario() {
        Cliente cliente = Cliente.builder().activo(false).build();
        when(usuarioRepository.save(cliente)).thenReturn(cliente);

        assertSame(cliente, usuarioEstadoService.cambiarEstado(cliente, true));

        assertTrue(cliente.isActivo());
        verify(usuarioRepository).save(cliente);
    }
}
