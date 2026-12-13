package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class PasswordService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    public PasswordService(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario cambiarPassword(
            Long id,
            CambioPasswordRequest request
    ) {

        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"
                ));

        if (!usuario.isActivo()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Cuenta desactivada"
            );
        }

        String actual = request.passwordActual();
        String nueva = request.passwordNueva();

        // VALIDAR CONTRASEÑA ACTUAL

        if (
                actual == null ||
                        actual.isBlank() ||
                        actual.getBytes(StandardCharsets.UTF_8).length > 72 ||
                        !passwordEncoder.matches(
                                actual,
                                usuario.getPassword()
                        )
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña actual es incorrecta"
            );
        }

        // VALIDAR CONTRASEÑA NUEVA

        if (
                nueva == null ||
                        nueva.isBlank() ||
                        nueva.length() < 12 ||
                        nueva.getBytes(StandardCharsets.UTF_8).length > 72
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La nueva contraseña no es válida"
            );
        }

        // EVITAR REUTILIZAR CONTRASEÑA ACTUAL

        if (passwordEncoder.matches(
                nueva,
                usuario.getPassword()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La nueva contraseña debe ser diferente"
            );
        }

        // GUARDAR CONTRASEÑA CIFRADA CON HASH

        usuario.setPassword(
                passwordEncoder.encode(nueva)
        );

        usuario.setCambiarPassword(false);

        return repository.saveAndFlush(usuario);
    }
}