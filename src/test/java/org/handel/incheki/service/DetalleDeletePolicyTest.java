package org.handel.incheki.service;

import org.handel.incheki.mappers.DetalleAbastecimientoMapper;
import org.handel.incheki.mappers.DetalleVentaMapper;
import org.handel.incheki.mappers.VentaMapper;
import org.handel.incheki.repository.CajeroRepository;
import org.handel.incheki.repository.ClienteRepository;
import org.handel.incheki.repository.DetalleAbastecimientoRepository;
import org.handel.incheki.repository.DetalleVentaRepository;
import org.handel.incheki.repository.ProductoRepository;
import org.handel.incheki.repository.VentaRepository;
import org.handel.incheki.service.impl.DetalleAbastecimientoServiceImpl;
import org.handel.incheki.service.impl.DetalleVentaServiceImpl;
import org.handel.incheki.service.impl.VentaServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class DetalleDeletePolicyTest {

    @Test
    void rechazaBorrarDetalleDeVentaSinConsultarNiModificarDatos() {
        DetalleVentaRepository repository = mock(DetalleVentaRepository.class);
        DetalleVentaServiceImpl service = new DetalleVentaServiceImpl(
                repository, mock(DetalleVentaMapper.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.delete(1L));

        assertSame(HttpStatus.METHOD_NOT_ALLOWED, exception.getStatusCode());
        verifyNoInteractions(repository);
    }

    @Test
    void rechazaBorrarDetalleDeAbastecimientoSinAlterarInventario() {
        DetalleAbastecimientoRepository repository = mock(DetalleAbastecimientoRepository.class);
        DetalleAbastecimientoServiceImpl service = new DetalleAbastecimientoServiceImpl(
                repository, mock(DetalleAbastecimientoMapper.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.delete(1L));

        assertSame(HttpStatus.METHOD_NOT_ALLOWED, exception.getStatusCode());
        verifyNoInteractions(repository);
    }

    @Test
    void servicioDeVentaTambienImpideBorradoFisico() {
        VentaRepository repository = mock(VentaRepository.class);
        VentaServiceImpl service = new VentaServiceImpl(
                repository,
                mock(VentaMapper.class),
                mock(CajeroRepository.class),
                mock(ClienteRepository.class),
                mock(ProductoRepository.class));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.delete(1L));

        assertSame(HttpStatus.METHOD_NOT_ALLOWED, exception.getStatusCode());
        verifyNoInteractions(repository);
    }
}
