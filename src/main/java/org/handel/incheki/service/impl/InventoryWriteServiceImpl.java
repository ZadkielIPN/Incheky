package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.enums.TipoMovimiento;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.model.MovimientoInventario;
import org.handel.incheki.model.Producto;
import org.handel.incheki.repository.MovimientoInventarioRepository;
import org.handel.incheki.repository.ProductoRepository;
import org.handel.incheki.service.InventoryWriteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class InventoryWriteServiceImpl implements InventoryWriteService {

    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    @Override
    @Transactional
    public Producto registrarEntrada(Long productoId, int cantidad, BigDecimal costoUnitario,
                                     String referenciaTipo, Long referenciaId) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de entrada debe ser mayor a cero.");
        }
        Producto producto = lockProducto(productoId);
        int stockAnterior = producto.getStock();
        BigDecimal costoAnterior = producto.getCostoPromedio();
        if (stockAnterior > 0 && costoAnterior == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede valorar el inventario existente de "
                            + producto.getNombre()
                            + ". Revisa su historial de abastecimientos.");
        }
        BigDecimal costoNuevo = stockAnterior == 0
                ? costoUnitario
                : costoAnterior.multiply(BigDecimal.valueOf(stockAnterior))
                        .add(costoUnitario.multiply(BigDecimal.valueOf(cantidad)))
                        .divide(BigDecimal.valueOf(stockAnterior + cantidad), 6, RoundingMode.HALF_UP);
        producto.setCostoPromedio(costoNuevo.setScale(6, RoundingMode.HALF_UP));
        producto.setStock(stockAnterior + cantidad);
        productoRepository.save(producto);
        registrarMovimiento(TipoMovimiento.COMPRA, producto, cantidad,
                costoUnitario, referenciaTipo, referenciaId, null);
        return producto;
    }

    @Override
    @Transactional
    public Producto registrarSalida(Long productoId, int cantidad, String referenciaTipo,
                                    Long referenciaId) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad de salida debe ser mayor a cero.");
        }
        Producto producto = lockProducto(productoId);
        if (!producto.isActivo()) {
            throw new IllegalArgumentException("El producto " + producto.getNombre() + " está inactivo.");
        }
        if (producto.getStock() < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente para " + producto.getNombre() + ".");
        }
        producto.setStock(producto.getStock() - cantidad);
        productoRepository.save(producto);
        registrarMovimiento(TipoMovimiento.VENTA, producto, -cantidad,
                producto.getCostoPromedio(), referenciaTipo, referenciaId, null);
        return producto;
    }

    @Override
    @Transactional
    public Producto registrarAjuste(Long productoId, int cantidad, String motivo,
                                    String referenciaTipo, Long referenciaId) {
        if (cantidad == 0) {
            throw new IllegalArgumentException("El ajuste debe modificar el stock.");
        }
        Producto producto = lockProducto(productoId);
        int stockNuevo = producto.getStock() + cantidad;
        if (stockNuevo < 0) {
            throw new IllegalArgumentException("El ajuste produciría stock negativo.");
        }
        producto.setStock(stockNuevo);
        productoRepository.save(producto);
        registrarMovimiento(TipoMovimiento.AJUSTE, producto, cantidad,
                producto.getCostoPromedio(), referenciaTipo, referenciaId, motivo);
        return producto;
    }

    private Producto lockProducto(Long productoId) {
        return productoRepository.findByIdForUpdate(productoId)
                .orElseThrow(() -> new ResourcesNotFoundException(
                        "Producto con id " + productoId + " no encontrado"));
    }

    private void registrarMovimiento(TipoMovimiento tipo, Producto producto, int cantidad,
                                     BigDecimal costoUnitario, String referenciaTipo,
                                     Long referenciaId, String motivo) {
        MovimientoInventario movimiento = MovimientoInventario.builder()
                .fecha(LocalDateTime.now(ZoneId.of("America/Mexico_City")))
                .tipo(tipo)
                .cantidad(cantidad)
                .stockResultante(producto.getStock())
                .costoUnitario(costoUnitario == null
                        ? null
                        : costoUnitario.setScale(6, RoundingMode.HALF_UP))
                .referenciaTipo(referenciaTipo)
                .referenciaId(referenciaId)
                .motivo(motivo)
                .producto(producto)
                .sucursal(producto.getSucursal())
                .build();
        movimientoRepository.save(movimiento);
    }
}
