package app.usuarios_service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/usuarios")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AdminUsuarioController {

    private final AdminUsuarioService service;

    public AdminUsuarioController(
            AdminUsuarioService service
    ) {
        this.service = service;
    }

    // LISTAR USUARIOS

    @GetMapping
    public List<UsuarioResponse> listar() {

        return service.listar()
                .stream()
                .map(this::convertir)
                .toList();
    }

    // BUSCAR USUARIO

    @GetMapping("/{id}")
    public UsuarioResponse buscar(
            @PathVariable Long id
    ) {

        return convertir(
                service.buscar(id)
        );
    }

    // CREAR USUARIO

    @PostMapping
    public ResponseEntity<UsuarioCreadoResponse> crear(
            @Valid @RequestBody CrearUsuarioRequest request
    ) {

        AdminUsuarioService.UsuarioCreado resultado =
                service.crear(
                        request.nombre(),
                        request.apellido(),
                        request.rol()
                );

        UsuarioCreadoResponse respuesta =
                new UsuarioCreadoResponse(
                        convertir(resultado.usuario()),
                        resultado.passwordTemporal()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(respuesta);
    }

    // EDITAR USUARIO

    @PutMapping("/{id}")
    public UsuarioResponse editar(
            @PathVariable Long id,
            @Valid @RequestBody EditarUsuarioRequest request
    ) {

        return convertir(
                service.editar(
                        id,
                        request.nombre(),
                        request.apellido()
                )
        );
    }

    // ACTIVAR O DESACTIVAR USUARIO

    @PatchMapping("/{id}/estado")
    public UsuarioResponse cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoUsuarioRequest request
    ) {

        return convertir(
                service.cambiarEstado(
                        id,
                        request.activo()
                )
        );
    }

    // RESTABLECER CONTRASEÑA

    @PostMapping("/{id}/restablecer-password")
    public ResponseEntity<UsuarioCreadoResponse> restablecerPassword(
            @PathVariable Long id
    ) {

        AdminUsuarioService.UsuarioCreado resultado =
                service.restablecerPassword(id);

        UsuarioCreadoResponse respuesta =
                new UsuarioCreadoResponse(
                        convertir(resultado.usuario()),
                        resultado.passwordTemporal()
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(respuesta);
    }

    // CONVERTIR A DTO

    private UsuarioResponse convertir(
            Usuario usuario
    ) {

        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.isActivo(),
                usuario.isCambiarPassword()
        );
    }

    // DTOs

    public record CrearUsuarioRequest(

            @NotBlank
            @Size(min = 2, max = 60)
            String nombre,

            @NotBlank
            @Size(max = 60)
            String apellido,

            @NotNull
            Rol rol

    ) {
    }

    public record EditarUsuarioRequest(

            @NotBlank
            @Size(min = 2, max = 60)
            String nombre,

            @NotBlank
            @Size(max = 60)
            String apellido

    ) {
    }

    public record EstadoUsuarioRequest(

            @NotNull
            Boolean activo

    ) {
    }

    public record UsuarioResponse(

            Long id,
            String nombre,
            String apellido,
            String correo,
            Rol rol,
            boolean activo,
            boolean cambiarPassword

    ) {
    }

    public record UsuarioCreadoResponse(

            UsuarioResponse usuario,
            String passwordTemporal

    ) {
    }
}