package org.handel.incheki.dtos.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UsuarioEstadoRequest {
    @NotNull
    private Boolean activo;
}
