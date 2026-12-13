package app.usuarios_service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final UsuarioRepository repository;
    private final PasswordService passwordService;
    private final PerfilService perfilService;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            UsuarioRepository repository,
            PasswordService passwordService,
            PerfilService perfilService
    ) {

        this.authService = authService;
        this.jwtService = jwtService;
        this.repository = repository;
        this.passwordService = passwordService;
        this.perfilService = perfilService;
    }

    // ==========================
    // INICIO DE SESIÓN
    // ==========================

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request
    ) {

        Usuario usuario =
                authService.autenticar(request);

        return generarRespuesta(usuario);
    }

    // ==========================
    // CAMBIAR CONTRASEÑA
    // ==========================

    @PostMapping("/cambiar-password")
    @PreAuthorize(
            "hasAnyRole('PENDIENTE_PASSWORD','ALUMNO','PROFESOR','ADMINISTRADOR')"
    )
    public LoginResponse cambiarPassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CambioPasswordRequest request
    ) {

        Long id = Long.valueOf(
                jwt.getSubject()
        );

        Usuario usuario =
                passwordService.cambiarPassword(
                        id,
                        request
                );

        return generarRespuesta(usuario);
    }

    // ==========================
    // CONSULTAR PERFIL
    // ==========================

    @GetMapping("/me")
    public PerfilResponse obtenerPerfil(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long id = Long.valueOf(
                jwt.getSubject()
        );

        Usuario usuario = repository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED
                        )
                );

        return new PerfilResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.isCambiarPassword()
        );
    }

    // ==========================
    // EDITAR PERFIL PROPIO
    // ==========================

    @PutMapping("/me")
    @PreAuthorize(
            "hasAnyRole('ALUMNO','PROFESOR','ADMINISTRADOR')"
    )
    public LoginResponse actualizarPerfil(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ActualizarPerfilRequest request
    ) {

        Long id = Long.valueOf(
                jwt.getSubject()
        );

        Usuario usuario =
                perfilService.actualizarPerfil(
                        id,
                        request.nombre(),
                        request.apellido()
                );

        return generarRespuesta(usuario);
    }

    // ==========================
    // GENERAR NUEVA SESIÓN
    // ==========================

    private LoginResponse generarRespuesta(
            Usuario usuario
    ) {

        return new LoginResponse(
                jwtService.generarToken(usuario),
                usuario.getId(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.isCambiarPassword()
        );
    }

    // ==========================
    // DTO PERFIL
    // ==========================

    public record PerfilResponse(
            Long id,
            String nombre,
            String apellido,
            String correo,
            Rol rol,
            boolean cambiarPassword
    ) {}

    // ==========================
    // DTO ACTUALIZAR PERFIL
    // ==========================

    public record ActualizarPerfilRequest(

            @NotBlank
            @Size(min = 2, max = 100)
            String nombre,

            @Size(max = 100)
            String apellido

    ) {}
}