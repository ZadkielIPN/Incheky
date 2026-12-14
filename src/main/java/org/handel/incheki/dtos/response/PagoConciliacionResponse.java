package org.handel.incheki.dtos.response;

import lombok.Builder;
import lombok.Getter;
import org.handel.incheki.enums.EstadoPagoPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PagoConciliacionResponse {
    private Long pagoId;
    private Long pedidoId;
    private EstadoPagoPedido estado;
    private BigDecimal importe;
    private BigDecimal importeReembolsado;
    private String moneda;
    private LocalDateTime fechaActualizacion;
}
