package org.handel.incheki.dtos.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class CarritoResponse {
    private Long id;
    private Long clienteId;
    private LocalDateTime fechaActualizacion;
    private List<DetalleCarritoResponse> detalles;
    private BigDecimal subtotal;
    private BigDecimal total;
}
