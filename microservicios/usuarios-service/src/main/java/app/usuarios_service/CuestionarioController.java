package app.usuarios_service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cuestionarios")
public class CuestionarioController {

    private final CuestionarioService service;

    public CuestionarioController(
            CuestionarioService service
    ) {
        this.service = service;
    }

    // ==========================
    // CREAR: SOLO PROFESORES
    // ==========================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PROFESOR')")
    public Map<String, Long> crear(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CrearRequest request
    ) {

        Long profesorId = Long.valueOf(
                jwt.getSubject()
        );

        Long id = service.crear(
                profesorId,
                request
        );

        return Map.of("id", id);
    }

    // ==========================
    // LISTAR POR MATERIA
    // ==========================

    @GetMapping
    @PreAuthorize(
            "hasAnyRole('ALUMNO','PROFESOR','ADMINISTRADOR')"
    )
    public List<CuestionarioService.ResumenCuestionario> listar(
            @RequestParam Integer materiaId
    ) {

        return service.listar(materiaId);
    }

    // ==========================
    // CONSULTAR CUESTIONARIO
    // ==========================

    @GetMapping("/{id}")
    @PreAuthorize(
            "hasAnyRole('ALUMNO','PROFESOR','ADMINISTRADOR')"
    )
    public CuestionarioService.DetalleCuestionario obtener(
            @PathVariable Long id
    ) {

        return service.obtener(id);
    }

    // ==========================
    // RESOLVER CUESTIONARIO
    // ==========================

    @PostMapping("/{id}/intentos")
    @PreAuthorize("hasAnyRole('ALUMNO','ADMINISTRADOR')")
    public CuestionarioService.Resultado resolver(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ResolverRequest request
    ) {

        Long usuarioId = Long.valueOf(
                jwt.getSubject()
        );

        return service.resolver(
                id,
                usuarioId,
                request
        );
    }

    // ==========================
    // RESULTADOS PROPIOS
    // ==========================

    @GetMapping("/mis-resultados")
    @PreAuthorize("hasAnyRole('ALUMNO','ADMINISTRADOR')")
    public List<Map<String, Object>> misResultados(
            @AuthenticationPrincipal Jwt jwt
    ) {

        return service.misResultados(
                Long.valueOf(jwt.getSubject())
        );
    }

    // ==========================
    // RESULTADOS DE ALUMNOS
    // ==========================

    @GetMapping("/{id}/resultados")
    @PreAuthorize(
            "hasAnyRole('PROFESOR','ADMINISTRADOR')"
    )
    public List<Map<String, Object>> resultados(
            @PathVariable Long id
    ) {

        return service.resultadosAlumnos(id);
    }

    // ==========================
    // DTO CREAR CUESTIONARIO
    // ==========================

    public record CrearRequest(

            @NotNull
            @Min(1)
            @Max(5)
            Integer materiaId,

            @NotBlank
            @Size(min = 3, max = 100)
            String titulo,

            @NotEmpty
            @Size(max = 50)
            List<@NotNull @Valid PreguntaRequest> preguntas

    ) {}

    // ==========================
    // DTO PREGUNTA
    // ==========================

    public record PreguntaRequest(

            @NotBlank
            @Size(max = 500)
            String enunciado,

            @NotNull
            @Size(min = 3, max = 3)
            List<@NotBlank @Size(max = 300) String> opciones,

            @NotNull
            @Min(0)
            @Max(2)
            Integer correctaIndex,

            @NotNull
            @Min(1)
            @Max(100)
            Integer puntos

    ) {}

    // ==========================
    // DTO RESOLVER
    // ==========================

    public record ResolverRequest(

            @NotEmpty
            @Size(max = 50)
            List<@NotNull @Valid RespuestaRequest> respuestas

    ) {}

    public record RespuestaRequest(

            @NotNull
            @Positive
            Long preguntaId,

            @NotNull
            @Min(0)
            @Max(2)
            Integer alternativa

    ) {}
}