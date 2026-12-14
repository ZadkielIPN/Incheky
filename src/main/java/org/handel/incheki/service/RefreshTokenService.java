package org.handel.incheki.service;

import org.handel.incheki.model.Usuario;

public interface RefreshTokenService {
    String issue(Usuario usuario);
    RefreshResult rotate(String rawRefreshToken);
    void revoke(String rawRefreshToken);
    void revokeAllForUser(Long usuarioId);

    record RefreshResult(Usuario usuario, String rawRefreshToken) {}
}
