package org.handel.incheki.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.handel.incheki.enums.UnidadMedida;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@Builder
@Table(name = "productos")
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String nombre;

    @NotBlank
    @Column(nullable = false)
    private String descripcion;

    @NotNull
    @DecimalMin(value = "0.00")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @NotNull
    @DecimalMin(value = "0.00")
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal peso;

    @NotNull
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "5.0")
    @Column(nullable = false, precision = 2, scale = 1)
    @Builder.Default
    private BigDecimal valoracion = new BigDecimal("0.0");

    @NotNull
    @Column(nullable = false)
    @Min(value = 0)
    private Integer stock;

    @Builder.Default
    @Column(name = "costo_promedio", nullable = false, precision = 12, scale = 6)
    private BigDecimal costoPromedio = BigDecimal.ZERO.setScale(6);

    @Column(nullable = false)
    @Builder.Default
    private boolean activo = true;

    @NotBlank
    @Size(max = 50)
    @Column(nullable = false, unique = true, name = "codigo_barras", length = 50)
    private String codigoBarras;

    @NotNull
    @Column(nullable = false, name = "unidad_medida")
    @Enumerated(EnumType.STRING)
    private UnidadMedida unidadMedida;

    @Column(name = "fecha_caducidad")
    private LocalDate fechaCaducidad;

    @Column(name = "imagen")
    private String imagen;

    @ManyToMany
    @JoinTable(
            name = "promociones_productos",
            joinColumns = @JoinColumn(name = "producto_id"),
            inverseJoinColumns = @JoinColumn(name = "promocion_id")
    )
    @Builder.Default
    private Set<Promocion> promociones = new HashSet<>();

    @ManyToOne
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;
}
