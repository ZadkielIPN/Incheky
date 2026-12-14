package org.handel.incheki.dtos.response;

import lombok.Builder;
import lombok.Getter;
import org.handel.incheki.enums.EstadoPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class PedidoResponse {
    private Long id;
    private Long clienteId;
    private Long sucursalId;
    private EstadoPedido estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;
    private LocalDateTime expiresAt;
    private List<DetallePedidoResponse> detalles;
    private BigDecimal subtotal;
    private BigDecimal descuentoPromociones;
    private BigDecimal descuentoLealtad;
    private BigDecimal descuentoPuntos;
    private BigDecimal impuestoImporte;
    private BigDecimal total;
}
