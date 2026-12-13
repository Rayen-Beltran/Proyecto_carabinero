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
    // TODOS LOS ROLES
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
    // ALUMNOS Y PROFESORES
    // ==========================

    @GetMapping("/{id}")
    @PreAuthorize(
            "hasAnyRole('ALUMNO','PROFESOR')"
    )
    public CuestionarioService.DetalleCuestionario obtener(
            @PathVariable Long id
    ) {

        return service.obtener(id);
    }

    // ==========================
    // OBTENER PARA EDITAR
    // SOLO PROFESOR PROPIETARIO
    // ==========================

    @GetMapping("/{id}/editar")
    @PreAuthorize("hasRole('PROFESOR')")
    public CrearRequest obtenerParaEditar(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long profesorId = Long.valueOf(
                jwt.getSubject()
        );

        return service.obtenerParaEditar(
                id,
                profesorId
        );
    }

    // ==========================
    // EDITAR CUESTIONARIO
    // SOLO PROFESOR PROPIETARIO
    // ==========================

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PROFESOR')")
    public void editar(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CrearRequest request
    ) {

        Long profesorId = Long.valueOf(
                jwt.getSubject()
        );

        service.editar(
                id,
                profesorId,
                request
        );
    }

    // ==========================
    // ELIMINAR CUESTIONARIO
    // SOLO PROFESOR PROPIETARIO
    // ==========================

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PROFESOR')")
    public void eliminar(
            @PathVariable Long id,
            @AuthenticationPrincipal Jwt jwt
    ) {

        Long profesorId = Long.valueOf(
                jwt.getSubject()
        );

        service.eliminar(
                id,
                profesorId
        );
    }

    // ==========================
    // RESOLVER CUESTIONARIO
    // SOLO ALUMNOS
    // ==========================

    @PostMapping("/{id}/intentos")
    @PreAuthorize("hasRole('ALUMNO')")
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
    // SOLO ALUMNOS
    // ==========================

    @GetMapping("/mis-resultados")
    @PreAuthorize("hasRole('ALUMNO')")
    public List<Map<String, Object>> misResultados(
            @AuthenticationPrincipal Jwt jwt
    ) {

        return service.misResultados(
                Long.valueOf(jwt.getSubject())
        );
    }

    // ==========================
    // RESULTADOS DE ALUMNOS
    // PROFESORES Y ADMINISTRADOR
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
    // DTO CREAR Y EDITAR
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
    // DTO RESOLVER CUESTIONARIO
    // ==========================

    public record ResolverRequest(

            @NotEmpty
            @Size(max = 50)
            List<@NotNull @Valid RespuestaRequest> respuestas

    ) {}

    // ==========================
    // DTO RESPUESTA DEL ALUMNO
    // ==========================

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