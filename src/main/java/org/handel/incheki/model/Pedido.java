package org.handel.incheki.model;

import jakarta.persistence.*;
import lombok.*;
import org.handel.incheki.enums.EstadoPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@Table(name = "pedidos")
public class Pedido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sucursal_id", nullable = false)
    private Sucursal sucursal;

    @Column(name = "confirmacion_key", nullable = false, length = 64)
    private String confirmacionKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoPedido estado;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "descuento_promociones", nullable = false, precision = 10, scale = 2)
    private BigDecimal descuentoPromociones;

    @Column(name = "descuento_lealtad", nullable = false, precision = 10, scale = 2)
    private BigDecimal descuentoLealtad;

    @Column(name = "descuento_puntos", nullable = false, precision = 10, scale = 2)
    private BigDecimal descuentoPuntos;

    @Column(name = "impuesto_importe", nullable = false, precision = 10, scale = 2)
    private BigDecimal impuestoImporte;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "puntos_utilizados", nullable = false)
    private Integer puntosUtilizados;

    @Column(name = "puntos_ganados", nullable = false)
    private Integer puntosGanados;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<DetallePedido> detalles = new ArrayList<>();

    @Version
    private Long version;

    public void addDetalle(DetallePedido detalle) {
        detalle.setPedido(this);
        detalles.add(detalle);
    }
}
