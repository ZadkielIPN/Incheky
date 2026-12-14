package org.handel.incheki.service;

import org.handel.incheki.model.Producto;

import java.math.BigDecimal;

public interface InventoryWriteService {
    Producto registrarEntrada(Long productoId, int cantidad, BigDecimal costoUnitario,
                              String referenciaTipo, Long referenciaId);

    Producto registrarSalida(Long productoId, int cantidad, String referenciaTipo,
                             Long referenciaId);

    Producto registrarAjuste(Long productoId, int cantidad, String motivo,
                             String referenciaTipo, Long referenciaId);
}
