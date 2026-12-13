package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

@Service
public class AdminUsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final GeneradorCorreo generadorCorreo;

    private final SecureRandom random = new SecureRandom();

    public AdminUsuarioService(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            GeneradorCorreo generadorCorreo
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.generadorCorreo = generadorCorreo;
    }

    // LISTAR USUARIOS

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return repository.findAll();
    }

    // BUSCAR USUARIO

    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario no encontrado"
                        )
                );
    }

    // CREAR USUARIO

    @Transactional
    public UsuarioCreado crear(
            String nombre,
            String apellido,
            Rol rol
    ) {

        if (rol != Rol.ALUMNO && rol != Rol.PROFESOR) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Solo se pueden crear alumnos y profesores"
            );
        }

        String correo;

        try {

            correo = generadorCorreo.generar(
                    nombre,
                    apellido,
                    rol
            );

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    e.getMessage()
            );
        }

        String passwordTemporal =
                generarPasswordTemporal();

        Usuario usuario = new Usuario();

        usuario.setNombre(nombre.trim());
        usuario.setApellido(apellido.trim());
        usuario.setCorreo(correo);
        usuario.setRol(rol);
        usuario.setActivo(true);
        usuario.setCambiarPassword(true);

        usuario.setPassword(
                passwordEncoder.encode(passwordTemporal)
        );

        try {

            usuario = repository.saveAndFlush(usuario);

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se pudo crear el usuario. Intenta nuevamente"
            );
        }

        return new UsuarioCreado(
                usuario,
                passwordTemporal
        );
    }

    // EDITAR USUARIO

    @Transactional
    public Usuario editar(
            Long id,
            String nombre,
            String apellido
    ) {

        Usuario usuario = buscar(id);

        protegerAdministrador(usuario);

        usuario.setNombre(nombre.trim());
        usuario.setApellido(apellido.trim());

        return repository.saveAndFlush(usuario);
    }

    // ACTIVAR O DESACTIVAR CUENTA

    @Transactional
    public Usuario cambiarEstado(
            Long id,
            boolean activo
    ) {

        Usuario usuario = buscar(id);

        protegerAdministrador(usuario);

        usuario.setActivo(activo);

        return repository.saveAndFlush(usuario);
    }

    // RESTABLECER CONTRASEÑA

    @Transactional
    public UsuarioCreado restablecerPassword(
            Long id
    ) {

        Usuario usuario = buscar(id);

        protegerAdministrador(usuario);

        if (!usuario.isActivo()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Debes activar la cuenta primero"
            );
        }

        String passwordTemporal =
                generarPasswordTemporal();

        usuario.setPassword(
                passwordEncoder.encode(passwordTemporal)
        );

        usuario.setCambiarPassword(true);

        usuario = repository.saveAndFlush(usuario);

        return new UsuarioCreado(
                usuario,
                passwordTemporal
        );
    }

    // PROTEGER ADMINISTRADOR

    private void protegerAdministrador(
            Usuario usuario
    ) {

        if (usuario.getRol() == Rol.ADMINISTRADOR) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No se puede modificar al administrador desde este panel"
            );
        }
    }

    // GENERAR CONTRASEÑA SEGURA

    private String generarPasswordTemporal() {

        byte[] bytes = new byte[18];

        random.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    public record UsuarioCreado(
            Usuario usuario,
            String passwordTemporal
    ) {
    }
}