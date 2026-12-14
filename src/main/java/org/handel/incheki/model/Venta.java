package org.handel.incheki.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.handel.incheki.enums.MetodoPago;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
@Table(name = "ventas")
public class Venta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime fecha;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cajero_id", nullable = false)
    private Cajero cajero;

    @ManyToOne
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @OneToMany(
            mappedBy = "venta",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @Builder.Default
    private List<DetalleVenta> detalles = new ArrayList<>();

    @NotNull
    @DecimalMin(value = "0.00")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @NotNull
    @DecimalMin(value = "0.00")
    @Column(nullable = false, name = "descuento", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal descuento = BigDecimal.ZERO;

    @NotNull
    @Min(0)
    @Column(nullable = false, name = "puntos_utilizados")
    @Builder.Default
    private Integer puntosUtilizados = 0;

    @NotNull
    @Min(0)
    @Column(nullable = false, name = "puntos_ganados")
    @Builder.Default
    private Integer puntosGanados = 0;

    @NotNull
    @Column(nullable = false, name = "metodo_pago")
    @Enumerated(EnumType.STRING)
    private MetodoPago metodoPago;

    @DecimalMin(value = "0.00")
    @Column(name = "efectivo_recibido", precision = 10, scale = 2)
    private BigDecimal efectivoRecibido;

    @DecimalMin(value = "0.00")
    @Column(name = "cambio", precision = 10, scale = 2)
    private BigDecimal cambio;

    @ManyToOne
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;
}
