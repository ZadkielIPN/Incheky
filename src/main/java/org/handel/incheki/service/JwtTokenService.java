package org.handel.incheki.service;

import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.model.Usuario;

public interface JwtTokenService {
    String issueAccessToken(Usuario usuario);
    UsuarioSession issueSession(Usuario usuario);
}
