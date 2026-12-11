package org.handel.incheki.service;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.repository.AdministradorRepository;
import org.handel.incheki.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UsuarioEstadoService {
    private final UsuarioRepository usuarioRepository;
    private final AdministradorRepository administradorRepository;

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
        return usuarioRepository.save(usuario);
    }
}
