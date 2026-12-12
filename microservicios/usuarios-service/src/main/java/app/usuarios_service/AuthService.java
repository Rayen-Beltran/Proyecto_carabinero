package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public Usuario autenticar(LoginRequest request) {

        if (request.correo() == null ||
                request.password() == null ||
                request.password().getBytes(
                        StandardCharsets.UTF_8
                ).length > 72) {
            throw credencialesInvalidas();
        }

        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        Usuario usuario = repository.findByCorreo(correo)
                .orElseThrow(this::credencialesInvalidas);

        if (!passwordEncoder.matches(
                request.password(),
                usuario.getPassword()
        )) {
            throw credencialesInvalidas();
        }

        if (!usuario.isActivo()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "La cuenta está desactivada"
            );
        }

        Rol rolEsperado;

        try {
            rolEsperado = IdentificadorRol.identificar(correo);
        } catch (IllegalArgumentException e) {
            throw credencialesInvalidas();
        }

        if (usuario.getRol() != rolEsperado) {
            throw credencialesInvalidas();
        }

        return usuario;
    }

    private ResponseStatusException credencialesInvalidas() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Correo o contraseña incorrectos"
        );
    }
}