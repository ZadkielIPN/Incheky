package org.handel.incheki.service;

import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.mappers.ProductoMapper;
import org.handel.incheki.mappers.PromocionMapper;
import org.handel.incheki.mappers.ProveedorMapper;
import org.handel.incheki.model.Producto;
import org.handel.incheki.model.Promocion;
import org.handel.incheki.model.Proveedor;
import org.handel.incheki.repository.ProductoRepository;
import org.handel.incheki.repository.PromocionRepository;
import org.handel.incheki.repository.ProveedorRepository;
import org.handel.incheki.service.impl.ProductoServiceImpl;
import org.handel.incheki.service.impl.PromocionServiceImpl;
import org.handel.incheki.service.impl.ProveedorServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BajaLogicaServiceTest {

    @Test
    void desactivaProductoSinBorrarlo() {
        ProductoRepository repository = mock(ProductoRepository.class);
        Producto producto = Producto.builder().activo(true).build();
        when(repository.findById(1L)).thenReturn(Optional.of(producto));
        when(repository.save(producto)).thenReturn(producto);
        ProductoServiceImpl service = new ProductoServiceImpl(repository, mock(ProductoMapper.class));

        service.delete(1L);

        assertFalse(producto.isActivo());
        verify(repository).save(producto);
        verify(repository, org.mockito.Mockito.never()).delete(producto);
    }

    @Test
    void desactivaProveedorSinBorrarlo() {
        ProveedorRepository repository = mock(ProveedorRepository.class);
        Proveedor proveedor = Proveedor.builder().activo(true).build();
        when(repository.findById(1L)).thenReturn(Optional.of(proveedor));
        when(repository.save(proveedor)).thenReturn(proveedor);
        ProveedorServiceImpl service = new ProveedorServiceImpl(repository, mock(ProveedorMapper.class));

        service.delete(1L);

        assertFalse(proveedor.isActivo());
        verify(repository).save(proveedor);
        verify(repository, org.mockito.Mockito.never()).delete(proveedor);
    }

    @Test
    void desactivaPromocionSinRomperLaRelacionConProductos() {
        PromocionRepository repository = mock(PromocionRepository.class);
        Promocion promocion = Promocion.builder().activa(true).productos(new HashSet<>()).build();
        Producto producto = Producto.builder().activo(true).build();
        promocion.getProductos().add(producto);
        producto.getPromociones().add(promocion);
        when(repository.findById(1L)).thenReturn(Optional.of(promocion));
        when(repository.save(promocion)).thenReturn(promocion);
        PromocionServiceImpl service = new PromocionServiceImpl(
                repository, mock(PromocionMapper.class), mock(ProductoRepository.class));

        service.delete(1L);

        assertFalse(promocion.isActiva());
        assertSame(promocion, producto.getPromociones().iterator().next());
        verify(repository).save(promocion);
        verify(repository, org.mockito.Mockito.never()).delete(promocion);
    }

    @Test
    void productoNoExistenteConservaLaRespuesta404() {
        ProductoRepository repository = mock(ProductoRepository.class);
        when(repository.findById(1L)).thenReturn(Optional.empty());
        ProductoServiceImpl service = new ProductoServiceImpl(repository, mock(ProductoMapper.class));

        assertThrows(ResourcesNotFoundException.class, () -> service.delete(1L));
    }
}
