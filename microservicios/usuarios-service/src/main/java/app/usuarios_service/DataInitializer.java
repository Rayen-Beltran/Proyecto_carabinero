package app.usuarios_service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.env.Environment;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(
        name = "app.seed.enabled",
        havingValue = "true"
)
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public DataInitializer(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            Environment environment
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // =========================
        // ALUMNOS
        // =========================

        crearUsuario(
                "Alonso", "Fuentes",
                "alfuentes@alumno.cl",
                Rol.ALUMNO, "ALUMNO_1_PASSWORD"
        );

        crearUsuario(
                "Benjamín", "Morales",
                "bemorales@alumno.cl",
                Rol.ALUMNO, "ALUMNO_2_PASSWORD"
        );

        crearUsuario(
                "Nicolás", "Vargas",
                "nivargas@alumno.cl",
                Rol.ALUMNO, "ALUMNO_3_PASSWORD"
        );

        crearUsuario(
                "Valentina", "Rojas",
                "varojas@alumno.cl",
                Rol.ALUMNO, "ALUMNO_4_PASSWORD"
        );

        crearUsuario(
                "Camila", "Torres",
                "catorres@alumno.cl",
                Rol.ALUMNO, "ALUMNO_5_PASSWORD"
        );

        // =========================
        // PROFESORES
        // =========================

        crearUsuario(
                "Rodrigo", "Salinas",
                "rosalinas@profe.cl",
                Rol.PROFESOR, "PROFESOR_1_PASSWORD"
        );

        crearUsuario(
                "Patricia", "Herrera",
                "paherrera@profe.cl",
                Rol.PROFESOR, "PROFESOR_2_PASSWORD"
        );

        crearUsuario(
                "Marcelo", "Contreras",
                "macontreras@profe.cl",
                Rol.PROFESOR, "PROFESOR_3_PASSWORD"
        );

        crearUsuario(
                "Daniela", "Muñoz",
                "damunoz@profe.cl",
                Rol.PROFESOR, "PROFESOR_4_PASSWORD"
        );

        crearUsuario(
                "Francisco", "Soto",
                "frsoto@profe.cl",
                Rol.PROFESOR, "PROFESOR_5_PASSWORD"
        );

        // =========================
        // ADMINISTRADOR
        // =========================

        crearUsuario(
                "Rayen", "",
                "rayen@admin.cl",
                Rol.ADMINISTRADOR, "ADMIN_PASSWORD"
        );

    } // Cierre del método run

    private void crearUsuario(
            String nombre,
            String apellido,
            String correo,
            Rol rol,
            String variablePassword
    ) {

        if (repository.existsByCorreo(correo)) {
            return;
        }

        String password =
                environment.getRequiredProperty(variablePassword);

        int longitudMinima =
                rol == Rol.ADMINISTRADOR ? 12 : 8;

        if (password.length() < longitudMinima ||
                password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Contraseña inicial inválida: "
                            + variablePassword
            );
        }

        Usuario usuario = new Usuario();

        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuario.setCambiarPassword(true);

        usuario.setPassword(
                passwordEncoder.encode(password)
        );

        repository.save(usuario);

        System.out.println("Usuario creado: " + correo);
    }
}