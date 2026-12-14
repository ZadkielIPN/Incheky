package org.handel.incheki.service;

import org.handel.incheki.enums.Rol;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.AdministradorRepository;
import org.handel.incheki.repository.RefreshTokenRepository;
import org.handel.incheki.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class UsuarioEstadoService {
    private final UsuarioRepository usuarioRepository;
    private final AdministradorRepository administradorRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public UsuarioEstadoService(UsuarioRepository usuarioRepository,
                                AdministradorRepository administradorRepository) {
        this(usuarioRepository, administradorRepository, null);
    }

    @Autowired
    public UsuarioEstadoService(UsuarioRepository usuarioRepository,
                                AdministradorRepository administradorRepository,
                                RefreshTokenRepository refreshTokenRepository) {
        this.usuarioRepository = usuarioRepository;
        this.administradorRepository = administradorRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public Usuario cambiarEstado(Usuario usuario, boolean activo) {
        if (usuario.isActivo() == activo) {
            return usuario;
        }

        if (!activo && usuario.getRol() == Rol.ADMINISTRADOR
                && administradorRepository.findAllActivosForUpdate().size() <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede desactivar al último administrador activo.");
        }

        usuario.setActivo(activo);
        usuario.setCredentialVersion(usuario.getCredentialVersion() + 1);
        Usuario saved = usuarioRepository.save(usuario);
        if (refreshTokenRepository != null) {
            refreshTokenRepository.revokeAllForUser(usuario.getId(), java.time.Instant.now());
        }
        return saved;
    }
}
