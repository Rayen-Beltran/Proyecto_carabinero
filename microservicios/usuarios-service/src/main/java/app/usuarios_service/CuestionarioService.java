package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

        int ordenPregunta = 0;

        for (var pregunta : request.preguntas()) {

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

        return cuestionarioId;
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

    @Transactional(readOnly = true)
    public DetalleCuestionario obtener(Long id) {

        String titulo = obtenerTitulo(id);

        List<PreguntaInterna> preguntas =
                obtenerPreguntas(id);

        List<PreguntaVisible> visibles =
                new ArrayList<>();

        for (PreguntaInterna pregunta : preguntas) {

            List<String> opciones = jdbc.query(
                    """
                    SELECT texto
                    FROM public.alternativas
                    WHERE pregunta_id = ?
                    ORDER BY orden
                    """,
                    (rs, row) -> rs.getString("texto"),
                    pregunta.id()
            );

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
    // RESOLVER CUESTIONARIO
    // ==========================

    @Transactional
    public Resultado resolver(
            Long cuestionarioId,
            Long usuarioId,
            CuestionarioController.ResolverRequest request
    ) {

        obtenerTitulo(cuestionarioId);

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

        if (preguntas.isEmpty() ||
                respuestas.size() != preguntas.size()) {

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

            if (alternativa == null) {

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
    // MÉTODOS INTERNOS
    // ==========================

    private String obtenerTitulo(Long id) {

        return jdbc.query(
                        """
                        SELECT titulo
                        FROM public.cuestionarios
                        WHERE id = ? AND activo = TRUE
                        """,
                        (rs, row) -> rs.getString("titulo"),
                        id
                ).stream().findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Cuestionario no encontrado"
                        )
                );
    }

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

    private record PreguntaInterna(
            Long id,
            String enunciado,
            int puntos,
            int correctaIndex
    ) {}
}