package org.handel.incheki.service;

import org.handel.incheki.model.MovimientoInventario;
import org.handel.incheki.model.Producto;
import org.handel.incheki.repository.MovimientoInventarioRepository;
import org.handel.incheki.repository.ProductoRepository;
import org.handel.incheki.service.impl.InventoryWriteServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryWriteServiceTest {

    @Test
    void rechazaSalidaCuandoElStockNoAlcanza() {
        ProductoRepository productoRepository = mock(ProductoRepository.class);
        MovimientoInventarioRepository movimientoRepository =
                mock(MovimientoInventarioRepository.class);
        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Producto");
        producto.setActivo(true);
        producto.setStock(2);
        when(productoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(producto));

        InventoryWriteServiceImpl service = new InventoryWriteServiceImpl(
                productoRepository, movimientoRepository);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarSalida(1L, 3, "VENTA", 10L));

        verify(productoRepository, never()).save(any());
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void registraEntradaYRecalculaCostoPromedio() {
        ProductoRepository productoRepository = mock(ProductoRepository.class);
        MovimientoInventarioRepository movimientoRepository =
                mock(MovimientoInventarioRepository.class);
        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Producto");
        producto.setActivo(true);
        producto.setStock(4);
        producto.setCostoPromedio(new BigDecimal("10.000000"));
        when(productoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(producto));

        InventoryWriteServiceImpl service = new InventoryWriteServiceImpl(
                productoRepository, movimientoRepository);

        Producto actualizado = service.registrarEntrada(
                1L, 2, new BigDecimal("20.00"), "ABASTECIMIENTO", 7L);

        assertEquals(6, actualizado.getStock());
        assertEquals(new BigDecimal("13.333333"), actualizado.getCostoPromedio());
        verify(productoRepository).save(producto);
        verify(movimientoRepository).save(any(MovimientoInventario.class));
    }

    @Test
    void rechazaAjusteQueProduceStockNegativo() {
        ProductoRepository productoRepository = mock(ProductoRepository.class);
        MovimientoInventarioRepository movimientoRepository =
                mock(MovimientoInventarioRepository.class);
        Producto producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Producto");
        producto.setActivo(true);
        producto.setStock(1);
        when(productoRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(producto));

        InventoryWriteServiceImpl service = new InventoryWriteServiceImpl(
                productoRepository, movimientoRepository);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrarAjuste(
                        1L, -2, "Caducado", "ABASTECIMIENTO", 9L));

        verify(productoRepository, never()).save(any());
        verify(movimientoRepository, never()).save(any());
    }
}
