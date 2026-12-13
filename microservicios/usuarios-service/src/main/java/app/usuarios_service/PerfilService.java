package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PerfilService {

    private final UsuarioRepository repository;

    public PerfilService(
            UsuarioRepository repository
    ) {
        this.repository = repository;
    }

    // ==========================
    // ACTUALIZAR PERFIL PROPIO
    // ==========================

    @Transactional
    public Usuario actualizarPerfil(
            Long id,
            String nombre,
            String apellido
    ) {

        Usuario usuario = repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario no encontrado"
                        )
                );

        if (!usuario.isActivo()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cuenta desactivada"
            );
        }

        if (usuario.isCambiarPassword()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Debes cambiar tu contraseña inicial"
            );
        }

        validarNombre(nombre);
        validarApellido(apellido);

        usuario.setNombre(nombre.trim());

        usuario.setApellido(
                apellido == null || apellido.isBlank()
                        ? null
                        : apellido.trim()
        );

        return repository.saveAndFlush(usuario);
    }

    // ==========================
    // VALIDACIONES
    // ==========================

    private void validarNombre(String nombre) {

        if (
                nombre == null ||
                        nombre.trim().length() < 2 ||
                        nombre.trim().length() > 100 ||
                        nombre.chars().anyMatch(Character::isISOControl)
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre debe tener entre 2 y 100 caracteres"
            );
        }

        if (!nombre.matches("[\\p{L}\\p{M} .'-]+")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre contiene caracteres inválidos"
            );
        }

        if (nombre.codePoints().noneMatch(Character::isLetter)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nombre inválido"
            );
        }
    }

    private void validarApellido(String apellido) {

        if (apellido == null || apellido.isBlank()) {
            return;
        }

        if (
                apellido.trim().length() < 2 ||
                        apellido.trim().length() > 100 ||
                        !apellido.matches("[\\p{L}\\p{M} .'-]+") ||
                        apellido.codePoints().noneMatch(Character::isLetter)
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Apellido inválido"
            );
        }
    }
}