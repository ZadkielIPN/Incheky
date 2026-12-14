package org.handel.incheki.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.handel.incheki.enums.Rol;

@Entity
@Getter @Setter
@AllArgsConstructor @NoArgsConstructor
@SuperBuilder
@Table(name = "usuarios")
@Inheritance(strategy = InheritanceType.JOINED)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public abstract class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String nombre;

    @NotBlank
    @Column(nullable = false)
    private String apellido;

    @Email
    @Column(unique = true ,nullable = false)
    private String email;

    @NotBlank
    @Column(nullable = false)
    private String contrasena;

    @NotNull
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Rol rol;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    @Builder.Default
    @Column(name = "email_verificado", nullable = false)
    private boolean emailVerificado = true;

    @Builder.Default
    @Column(name = "credential_version", nullable = false)
    private int credentialVersion = 0;

    @Column(name = "uid_nfc", unique = true)
    private String uidNfc;

    @ManyToOne
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;
}
