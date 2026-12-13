package app.usuarios_service;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            UsuarioRepository repository,
            PasswordService passwordService
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.repository = repository;
        this.passwordService = passwordService;
    }

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request
    ) {

        Usuario usuario = authService.autenticar(request);

        return generarRespuesta(usuario);
    }

    @PostMapping("/cambiar-password")
    public LoginResponse cambiarPassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CambioPasswordRequest request
    ) {

        Long id = Long.valueOf(jwt.getSubject());

        Usuario usuario = passwordService.cambiarPassword(
                id,
                request
        );

        return generarRespuesta(usuario);
    }

    @GetMapping("/me")
    public PerfilResponse obtenerPerfil(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long id = Long.valueOf(jwt.getSubject());

        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED
                ));

        return new PerfilResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getRol(),
                usuario.isCambiarPassword()
        );
    }

    private LoginResponse generarRespuesta(Usuario usuario) {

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

    public record PerfilResponse(
            Long id,
            String nombre,
            String apellido,
            String correo,
            Rol rol,
            boolean cambiarPassword
    ) {
    }
}