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

        if (!usuario.isCambiarPassword()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El cambio inicial ya fue realizado"
            );
        }

        if (request.passwordActual().getBytes(
                StandardCharsets.UTF_8).length > 72 ||
                !passwordEncoder.matches(
                        request.passwordActual(),
                        usuario.getPassword()
                )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña actual es incorrecta"
            );
        }

        String nueva = request.passwordNueva();

        if (nueva.length() < 12 ||
                nueva.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La nueva contraseña no es válida"
            );
        }

        if (passwordEncoder.matches(
                nueva,
                usuario.getPassword()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La nueva contraseña debe ser diferente"
            );
        }

        usuario.setPassword(
                passwordEncoder.encode(nueva)
        );

        usuario.setCambiarPassword(false);

        return repository.saveAndFlush(usuario);
    }
}