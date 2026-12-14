package org.handel.incheki.service;

import org.handel.incheki.dtos.request.AbastecimientoRequest;
import org.handel.incheki.dtos.request.DetalleAbastecimientoRequest;
import org.handel.incheki.mappers.AbastecimientoMapper;
import org.handel.incheki.model.Abastecimiento;
import org.handel.incheki.model.Proveedor;
import org.handel.incheki.repository.AbastecimientoRepository;
import org.handel.incheki.repository.ProductoRepository;
import org.handel.incheki.repository.ProveedorRepository;
import org.handel.incheki.service.impl.AbastecimientoServiceImpl;
import org.handel.incheki.service.InventoryWriteService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AbastecimientoProveedorActivoTest {

    @Test
    void rechazaNuevoAbastecimientoConProveedorInactivo() {
        AbastecimientoRepository abastecimientoRepository = mock(AbastecimientoRepository.class);
        AbastecimientoMapper abastecimientoMapper = mock(AbastecimientoMapper.class);
        ProductoRepository productoRepository = mock(ProductoRepository.class);
        ProveedorRepository proveedorRepository = mock(ProveedorRepository.class);
        InventoryCostService inventoryCostService = mock(InventoryCostService.class);
        InventoryWriteService inventoryWriteService = mock(InventoryWriteService.class);
        Proveedor proveedor = Proveedor.builder().activo(false).build();
        when(proveedorRepository.findById(5L)).thenReturn(Optional.of(proveedor));
        when(abastecimientoMapper.toEntity(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Abastecimiento.builder().build());
        AbastecimientoServiceImpl service = new AbastecimientoServiceImpl(
                abastecimientoRepository,
                abastecimientoMapper,
                proveedorRepository,
                inventoryCostService,
                inventoryWriteService);
        AbastecimientoRequest request = new AbastecimientoRequest();
        request.setProveedorId(5L);
        request.setDetalles(List.of(
                new DetalleAbastecimientoRequest(10L, 1, BigDecimal.ONE)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.create(request));

        assertTrue(exception.getStatusCode().isSameCodeAs(HttpStatus.CONFLICT));
        verifyNoInteractions(abastecimientoRepository, productoRepository, inventoryCostService);
    }
}
