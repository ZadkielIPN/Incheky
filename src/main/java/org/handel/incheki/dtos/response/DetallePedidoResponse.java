package org.handel.incheki.dtos.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class DetallePedidoResponse {
    private Long productoId;
    private String productoNombre;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal porcentajeDescuento;
    private BigDecimal descuentoImporte;
    private BigDecimal impuestoImporte;
    private BigDecimal subtotal;
    private BigDecimal total;
}
