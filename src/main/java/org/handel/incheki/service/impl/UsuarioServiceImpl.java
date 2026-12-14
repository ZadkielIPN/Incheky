package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.UsuarioProfileRequest;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.response.UsuarioResponse;
import org.handel.incheki.model.Usuario;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.mappers.UsuarioMapper;
import org.handel.incheki.repository.UsuarioRepository;
import org.handel.incheki.service.UsuarioEstadoService;
import org.handel.incheki.service.UsuarioService;
import org.handel.incheki.service.AccountActionTokenService;
import org.handel.incheki.service.RefreshTokenService;
import org.handel.incheki.enums.AccountActionPurpose;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {
    private final UsuarioRepository usuarioRepository;
    private final UsuarioMapper usuarioMapper;
    private final UsuarioEstadoService usuarioEstadoService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final AccountActionTokenService accountActionTokenService;

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse findById(Long id) {
        Usuario user = findUserById(id);

        return usuarioMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UsuarioSession login(String email, String contrasena) {
        String emailNormalizado = normalizarEmail(email);
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(emailNormalizado)
                .orElseThrow(() -> new ResourcesNotFoundException("Email o contraseña incorrectos"));

        if (!passwordEncoder.matches(contrasena, usuario.getContrasena())
                && !usuario.getContrasena().equals(contrasena)) {
            throw new ResourcesNotFoundException("Email o contraseña incorrectos");
        }
        if (!usuario.isActivo()) {
            throw new ResourcesNotFoundException("Email o contraseña incorrectos");
        }
        if (usuario instanceof org.handel.incheki.model.Cliente && !usuario.isEmailVerificado()) {
            throw new ResourcesNotFoundException("Email o contraseña incorrectos");
        }
        if (!usuario.getContrasena().startsWith("$2")) {
            usuario.setContrasena(passwordEncoder.encode(contrasena));
            usuarioRepository.save(usuario);
        }

        return usuarioMapper.toSession(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioSession loginNfc(String uidNfc) {
        String uidNormalizado = validarUidNfc(uidNfc);
        Usuario usuario = usuarioRepository.findByUidNfc(uidNormalizado)
                .orElseThrow(() -> new ResourcesNotFoundException("Tarjeta NFC no registrada"));

        if (!usuario.isActivo()) {
            throw new ResourcesNotFoundException("Tarjeta NFC no registrada");
        }
        if (usuario instanceof org.handel.incheki.model.Cliente && !usuario.isEmailVerificado()) {
            throw new ResourcesNotFoundException("Tarjeta NFC no registrada");
        }

        return usuarioMapper.toSession(usuario);
    }

    @Override
    @Transactional
    public UsuarioResponse asignarTarjetaNfc(Long id, String uidNfc) {
        Usuario usuario = findUserById(id);
        if (uidNfc == null || uidNfc.trim().isEmpty()) {
            usuario.setUidNfc(null);
            return usuarioMapper.toResponse(usuarioRepository.save(usuario));
        }

        String uidNormalizado = validarUidNfc(uidNfc);

        usuarioRepository.findByUidNfc(uidNormalizado)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new org.handel.incheki.exceptions.UidNfcDuplicadoException(
                            "El UID NFC " + uidNormalizado + " ya está asignado a otro usuario");
                });

        usuario.setUidNfc(uidNormalizado);
        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponse updateProfile(Long id, UsuarioProfileRequest request) {
        Usuario usuario = findUserById(id);
        String emailNormalizado = normalizarEmail(request.getEmail());
        boolean emailChanged = !emailNormalizado.equalsIgnoreCase(usuario.getEmail());
        boolean passwordChanged = request.getContrasena() != null && !request.getContrasena().isBlank();

        usuarioRepository.findByEmailIgnoreCase(emailNormalizado)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new org.handel.incheki.exceptions.EmailDuplicadoException(
                            "El email " + emailNormalizado + " ya está registrado");
                });

        usuario.setNombre(request.getNombre());
        usuario.setApellido(request.getApellido());
        usuario.setEmail(emailNormalizado);

        if (passwordChanged) {
            usuario.setContrasena(passwordEncoder.encode(request.getContrasena()));
        }

        if (emailChanged && usuario instanceof org.handel.incheki.model.Cliente cliente) {
            cliente.setEmailVerificado(false);
            accountActionTokenService.issue(cliente, AccountActionPurpose.EMAIL_VERIFICATION);
        }
        if (emailChanged || passwordChanged) {
            usuario.setCredentialVersion(usuario.getCredentialVersion() + 1);
            refreshTokenService.revokeAllForUser(id);
        }

        return usuarioMapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UsuarioResponse> findAll(Rol rol, String query, Pageable paginable) {
        Page<Usuario> users;

        if (rol != null) {
            users = usuarioRepository.findAllByRol(rol, paginable);
        } else if (query != null && !query.isBlank()) {
            users = usuarioRepository
                    .findByNombreContainingIgnoreCaseOrApellidoContainingIgnoreCaseOrEmailContainingIgnoreCase(
                            query.trim(), query.trim(), query.trim(), paginable);
        } else {
            users = usuarioRepository.findAll(paginable);
        }

        return users.map(usuarioMapper::toResponse);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Usuario user = findUserById(id);
        usuarioEstadoService.cambiarEstado(user, false);
    }

    @Override
    @Transactional
    public UsuarioResponse updateActive(Long id, boolean activo) {
        Usuario user = findUserById(id);
        Usuario updatedUser = usuarioEstadoService.cambiarEstado(user, activo);
        return usuarioMapper.toResponse(updatedUser);
    }

    private Usuario findUserById(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourcesNotFoundException("Usuario con id " + id + " no encontrado"));
    }

    private String validarUidNfc(String uidNfc) {
        if (uidNfc == null || uidNfc.trim().isEmpty()) {
            throw new org.handel.incheki.exceptions.UidNfcInvalidoException(
                    "El UID NFC no puede estar vacío");
        }

        String uidNormalizado = uidNfc.trim();
        if (uidNormalizado.length() > 255) {
            throw new org.handel.incheki.exceptions.UidNfcInvalidoException(
                    "El UID NFC no puede superar 255 caracteres");
        }

        return uidNormalizado;
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
