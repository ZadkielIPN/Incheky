package org.handel.incheki.dtos;

import lombok.Data;
import org.handel.incheki.enums.Rol;

@Data
public class UsuarioSession {
    private Long id;
    private String nombre;
    private String apellido;
    private String email;
    private String numeroTelefono;
    private Rol rol;
    private String accessToken;
    private Long expiresIn;

    public UsuarioSession() {
    }

    public UsuarioSession(Long id, String nombre, String apellido, String email,
                          String numeroTelefono, Rol rol) {
        this(id, nombre, apellido, email, numeroTelefono, rol, null, null);
    }

    public UsuarioSession(Long id, String nombre, String apellido, String email,
                          String numeroTelefono, Rol rol, String accessToken, Long expiresIn) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
        this.email = email;
        this.numeroTelefono = numeroTelefono;
        this.rol = rol;
        this.accessToken = accessToken;
        this.expiresIn = expiresIn;
    }
}
