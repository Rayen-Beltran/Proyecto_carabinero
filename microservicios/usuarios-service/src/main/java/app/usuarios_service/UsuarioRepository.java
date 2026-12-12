package app.usuarios_service;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    List<Usuario> findByRol(Rol rol);

    List<Usuario> findByActivo(boolean activo);

    List<Usuario> findByRolAndActivo(
            Rol rol,
            boolean activo
    );

    List<Usuario> findByNombreContainingIgnoreCase(
            String nombre
    );
}