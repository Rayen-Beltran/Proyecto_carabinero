package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CuestionarioService {

    private final JdbcTemplate jdbc;

    public CuestionarioService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ==========================
    // CREAR CUESTIONARIO
    // ==========================

    @Transactional
    public Long crear(
            Long profesorId,
            CuestionarioController.CrearRequest request
    ) {

        Long cuestionarioId = jdbc.queryForObject(
                """
                INSERT INTO public.cuestionarios
                (materia_id, profesor_id, titulo)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                request.materiaId(),
                profesorId,
                request.titulo().trim()
        );

        insertarPreguntas(
                cuestionarioId,
                request.preguntas()
        );

        return cuestionarioId;
    }

    // ==========================
    // INSERTAR PREGUNTAS
    // ==========================

    private void insertarPreguntas(
            Long cuestionarioId,
            List<CuestionarioController.PreguntaRequest> preguntas
    ) {

        int ordenPregunta = 0;

        for (var pregunta : preguntas) {

            Long preguntaId = jdbc.queryForObject(
                    """
                    INSERT INTO public.preguntas
                    (cuestionario_id, enunciado, puntos,
                     orden, correcta_index)
                    VALUES (?, ?, ?, ?, ?)
                    RETURNING id
                    """,
                    Long.class,
                    cuestionarioId,
                    pregunta.enunciado().trim(),
                    pregunta.puntos(),
                    ordenPregunta++,
                    pregunta.correctaIndex()
            );

            for (int i = 0; i < pregunta.opciones().size(); i++) {

                jdbc.update(
                        """
                        INSERT INTO public.alternativas
                        (pregunta_id, texto, orden)
                        VALUES (?, ?, ?)
                        """,
                        preguntaId,
                        pregunta.opciones().get(i).trim(),
                        i
                );
            }
        }
    }

    // ==========================
    // LISTAR CUESTIONARIOS
    // ==========================

    @Transactional(readOnly = true)
    public List<ResumenCuestionario> listar(Integer materiaId) {

        return jdbc.query(
                """
                SELECT c.id, c.materia_id, c.profesor_id,
                       c.titulo,
                       COUNT(p.id) AS cantidad,
                       COALESCE(SUM(p.puntos), 0) AS puntaje
                FROM public.cuestionarios c
                LEFT JOIN public.preguntas p
                    ON p.cuestionario_id = c.id
                WHERE c.materia_id = ?
                    AND c.activo = TRUE
                GROUP BY c.id, c.materia_id,
                         c.profesor_id, c.titulo
                ORDER BY c.id DESC
                """,
                (rs, row) -> new ResumenCuestionario(
                        rs.getLong("id"),
                        rs.getInt("materia_id"),
                        rs.getLong("profesor_id"),
                        rs.getString("titulo"),
                        rs.getInt("cantidad"),
                        rs.getInt("puntaje")
                ),
                materiaId
        );
    }

    // ==========================
    // OBTENER CUESTIONARIO
    // SIN MOSTRAR RESPUESTAS CORRECTAS
    // ==========================

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public DetalleCuestionario obtener(Long id) {

        String titulo = obtenerDatosActivo(
                id,
                false
        ).titulo();

        List<PreguntaInterna> preguntas =
                obtenerPreguntas(id);

        List<PreguntaVisible> visibles =
                new ArrayList<>();

        for (PreguntaInterna pregunta : preguntas) {

            List<String> opciones =
                    obtenerAlternativas(pregunta.id());

            visibles.add(
                    new PreguntaVisible(
                            pregunta.id(),
                            pregunta.enunciado(),
                            opciones,
                            pregunta.puntos()
                    )
            );
        }

        int puntajeMaximo = preguntas.stream()
                .mapToInt(PreguntaInterna::puntos)
                .sum();

        return new DetalleCuestionario(
                id,
                titulo,
                visibles,
                puntajeMaximo
        );
    }

    // ==========================
    // OBTENER PARA EDITAR
    // SOLO PROFESOR PROPIETARIO
    // ==========================

    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public CuestionarioController.CrearRequest obtenerParaEditar(
            Long id,
            Long profesorId
    ) {

        DatosCuestionario datos = verificarPropietario(
                id,
                profesorId,
                false
        );

        verificarSinIntentos(id);

        List<CuestionarioController.PreguntaRequest> preguntas =
                new ArrayList<>();

        for (PreguntaInterna pregunta : obtenerPreguntas(id)) {

            List<String> opciones =
                    obtenerAlternativas(pregunta.id());

            preguntas.add(
                    new CuestionarioController.PreguntaRequest(
                            pregunta.enunciado(),
                            opciones,
                            pregunta.correctaIndex(),
                            pregunta.puntos()
                    )
            );
        }

        return new CuestionarioController.CrearRequest(
                datos.materiaId(),
                datos.titulo(),
                preguntas
        );
    }

    // ==========================
    // EDITAR CUESTIONARIO
    // ==========================

    @Transactional
    public void editar(
            Long id,
            Long profesorId,
            CuestionarioController.CrearRequest request
    ) {

        DatosCuestionario datos = verificarPropietario(
                id,
                profesorId,
                true
        );

        verificarSinIntentos(id);

        if (datos.materiaId() != request.materiaId()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No puedes cambiar la materia del cuestionario"
            );
        }

        jdbc.update(
                """
                UPDATE public.cuestionarios
                SET titulo = ?
                WHERE id = ?
                """,
                request.titulo().trim(),
                id
        );

        jdbc.update(
                """
                DELETE FROM public.alternativas
                WHERE pregunta_id IN (
                    SELECT id
                    FROM public.preguntas
                    WHERE cuestionario_id = ?
                )
                """,
                id
        );

        jdbc.update(
                """
                DELETE FROM public.preguntas
                WHERE cuestionario_id = ?
                """,
                id
        );

        insertarPreguntas(
                id,
                request.preguntas()
        );
    }

    // ==========================
    // ELIMINAR CUESTIONARIO
    // ELIMINACION LOGICA
    // ==========================

    @Transactional
    public void eliminar(
            Long id,
            Long profesorId
    ) {

        verificarPropietario(
                id,
                profesorId,
                true
        );

        verificarSinIntentos(id);

        jdbc.update(
                """
                UPDATE public.cuestionarios
                SET activo = FALSE
                WHERE id = ?
                """,
                id
        );
    }

    // ==========================
    // RESOLVER CUESTIONARIO
    // ==========================

    @Transactional
    public Resultado resolver(
            Long cuestionarioId,
            Long usuarioId,
            CuestionarioController.ResolverRequest request
    ) {

        obtenerDatosActivo(
                cuestionarioId,
                true
        );

        List<PreguntaInterna> preguntas =
                obtenerPreguntas(cuestionarioId);

        Map<Long, Integer> respuestas =
                new HashMap<>();

        for (var respuesta : request.respuestas()) {

            if (respuestas.putIfAbsent(
                    respuesta.preguntaId(),
                    respuesta.alternativa()
            ) != null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Existen respuestas duplicadas"
                );
            }
        }

        if (
                preguntas.isEmpty() ||
                        respuestas.size() != preguntas.size()
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes responder todas las preguntas"
            );
        }

        int puntajeObtenido = 0;
        int puntajeMaximo = 0;

        for (PreguntaInterna pregunta : preguntas) {

            Integer alternativa =
                    respuestas.get(pregunta.id());

            if (
                    alternativa == null ||
                            alternativa < 0 ||
                            alternativa > 2
            ) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Respuesta inválida"
                );
            }

            puntajeMaximo += pregunta.puntos();

            if (alternativa == pregunta.correctaIndex()) {

                puntajeObtenido += pregunta.puntos();
            }
        }

        Long intentoId = jdbc.queryForObject(
                """
                INSERT INTO public.intentos_cuestionario
                (cuestionario_id, usuario_id,
                 puntaje_obtenido, puntaje_maximo)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                cuestionarioId,
                usuarioId,
                puntajeObtenido,
                puntajeMaximo
        );

        for (PreguntaInterna pregunta : preguntas) {

            int alternativa =
                    respuestas.get(pregunta.id());

            boolean correcta =
                    alternativa == pregunta.correctaIndex();

            jdbc.update(
                    """
                    INSERT INTO public.respuestas_alumno
                    (intento_id, pregunta_id,
                     alternativa_orden, correcta,
                     puntos_obtenidos)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    intentoId,
                    pregunta.id(),
                    alternativa,
                    correcta,
                    correcta ? pregunta.puntos() : 0
            );
        }

        return new Resultado(
                intentoId,
                puntajeObtenido,
                puntajeMaximo
        );
    }

    // ==========================
    // RESULTADOS DEL USUARIO
    // ==========================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> misResultados(
            Long usuarioId
    ) {

        return jdbc.queryForList(
                """
                SELECT i.id, i.cuestionario_id,
                       c.titulo, c.materia_id,
                       i.puntaje_obtenido,
                       i.puntaje_maximo, i.fecha
                FROM public.intentos_cuestionario i
                JOIN public.cuestionarios c
                    ON c.id = i.cuestionario_id
                WHERE i.usuario_id = ?
                ORDER BY i.fecha DESC
                """,
                usuarioId
        );
    }

    // ==========================
    // RESULTADOS DE LOS ALUMNOS
    // ==========================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> resultadosAlumnos(
            Long cuestionarioId
    ) {

        return jdbc.queryForList(
                """
                SELECT i.id,
                       u.id AS alumno_id,
                       u.nombre,
                       u.apellido,
                       u.correo,
                       i.puntaje_obtenido,
                       i.puntaje_maximo,
                       i.fecha
                FROM public.intentos_cuestionario i
                JOIN public.usuarios u
                    ON u.id = i.usuario_id
                WHERE i.cuestionario_id = ?
                    AND u.rol = 'ALUMNO'
                ORDER BY i.fecha DESC
                """,
                cuestionarioId
        );
    }

    // ==========================
    // VALIDAR PROPIETARIO
    // ==========================

    private DatosCuestionario verificarPropietario(
            Long id,
            Long profesorId,
            boolean bloquear
    ) {

        DatosCuestionario datos =
                obtenerDatosActivo(id, bloquear);

        if (!datos.profesorId().equals(profesorId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo puedes gestionar tus propios cuestionarios"
            );
        }

        return datos;
    }

    // ==========================
    // OBTENER DATOS DEL CUESTIONARIO
    // ==========================

    private DatosCuestionario obtenerDatosActivo(
            Long id,
            boolean bloquear
    ) {

        String sql = """
                SELECT profesor_id, materia_id, titulo
                FROM public.cuestionarios
                WHERE id = ?
                    AND activo = TRUE
                """;

        if (bloquear) {

            sql += " FOR UPDATE";
        }

        return jdbc.query(
                sql,
                (rs, row) -> new DatosCuestionario(
                        rs.getLong("profesor_id"),
                        rs.getInt("materia_id"),
                        rs.getString("titulo")
                ),
                id
        ).stream().findFirst().orElseThrow(() ->

                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cuestionario no encontrado"
                )
        );
    }

    // ==========================
    // PROTEGER EVALUACIONES REALIZADAS
    // ==========================

    private void verificarSinIntentos(Long id) {

        Long cantidad = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM public.intentos_cuestionario
                WHERE cuestionario_id = ?
                """,
                Long.class,
                id
        );

        if (cantidad != null && cantidad > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El cuestionario ya tiene respuestas de alumnos"
            );
        }
    }

    // ==========================
    // OBTENER PREGUNTAS
    // ==========================

    private List<PreguntaInterna> obtenerPreguntas(
            Long cuestionarioId
    ) {

        return jdbc.query(
                """
                SELECT id, enunciado,
                       puntos, correcta_index
                FROM public.preguntas
                WHERE cuestionario_id = ?
                ORDER BY orden
                """,
                (rs, row) -> new PreguntaInterna(
                        rs.getLong("id"),
                        rs.getString("enunciado"),
                        rs.getInt("puntos"),
                        rs.getInt("correcta_index")
                ),
                cuestionarioId
        );
    }

    // ==========================
    // OBTENER ALTERNATIVAS
    // ==========================

    private List<String> obtenerAlternativas(
            Long preguntaId
    ) {

        return jdbc.query(
                """
                SELECT texto
                FROM public.alternativas
                WHERE pregunta_id = ?
                ORDER BY orden
                """,
                (rs, row) -> rs.getString("texto"),
                preguntaId
        );
    }

    // ==========================
    // MODELOS DE RESPUESTA
    // ==========================

    public record ResumenCuestionario(
            Long id,
            int materiaId,
            Long profesorId,
            String titulo,
            int cantidadPreguntas,
            int puntajeMaximo
    ) {}

    public record PreguntaVisible(
            Long id,
            String enunciado,
            List<String> opciones,
            int puntos
    ) {}

    public record DetalleCuestionario(
            Long id,
            String titulo,
            List<PreguntaVisible> preguntas,
            int puntajeMaximo
    ) {}

    public record Resultado(
            Long intentoId,
            int puntajeObtenido,
            int puntajeMaximo
    ) {}

    // ==========================
    // MODELOS INTERNOS
    // ==========================

    private record PreguntaInterna(
            Long id,
            String enunciado,
            int puntos,
            int correctaIndex
    ) {}

    private record DatosCuestionario(
            Long profesorId,
            int materiaId,
            String titulo
    ) {}
}