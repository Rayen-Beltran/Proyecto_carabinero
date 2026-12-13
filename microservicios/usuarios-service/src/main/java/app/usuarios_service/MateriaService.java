package app.usuarios_service;

import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class MateriaService {

    private final JdbcTemplate jdbc;

    private static final long MAX_ARCHIVO =
            5L * 1024 * 1024;

    private static final Set<String> EXTENSIONES =
            Set.of(
                    "pdf",
                    "docx",
                    "pptx",
                    "xlsx",
                    "txt",
                    "jpg",
                    "jpeg",
                    "png"
            );

    public MateriaService(JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    // ==========================
    // LISTAR ANUNCIOS
    // ==========================

    public List<AnuncioMateria> listarAnuncios(
            Integer materiaId
    ) {

        validarMateria(materiaId);

        return jdbc.query(
                """
                SELECT a.id,
                       a.materia_id,
                       a.autor_id,
                       a.titulo,
                       a.detalle,
                       a.fecha,
                       CONCAT_WS(' ', u.nombre, u.apellido) AS autor
                FROM public.anuncios_materia a
                JOIN public.usuarios u
                    ON u.id = a.autor_id
                WHERE a.materia_id = ?
                ORDER BY a.id DESC
                """,
                (rs, row) -> new AnuncioMateria(
                        rs.getLong("id"),
                        rs.getInt("materia_id"),
                        rs.getLong("autor_id"),
                        rs.getString("autor"),
                        rs.getString("titulo"),
                        rs.getString("detalle"),
                        rs.getObject(
                                "fecha",
                                OffsetDateTime.class
                        )
                ),
                materiaId
        );
    }

    // ==========================
    // CREAR ANUNCIO
    // ==========================

    public Long crearAnuncio(
            Integer materiaId,
            Long autorId,
            String titulo,
            String detalle
    ) {

        validarMateria(materiaId);
        validarAnuncio(titulo, detalle);

        return jdbc.queryForObject(
                """
                INSERT INTO public.anuncios_materia
                (materia_id, autor_id, titulo, detalle)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                materiaId,
                autorId,
                titulo.trim(),
                detalle.trim()
        );
    }

    // ==========================
    // EDITAR ANUNCIO
    // ==========================

    public void editarAnuncio(
            Integer materiaId,
            Long anuncioId,
            String titulo,
            String detalle
    ) {

        validarMateria(materiaId);
        validarAnuncio(titulo, detalle);

        int actualizados = jdbc.update(
                """
                UPDATE public.anuncios_materia
                SET titulo = ?, detalle = ?
                WHERE id = ? AND materia_id = ?
                """,
                titulo.trim(),
                detalle.trim(),
                anuncioId,
                materiaId
        );

        if (actualizados == 0) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Anuncio no encontrado"
            );
        }
    }

    // ==========================
    // ELIMINAR ANUNCIO
    // ==========================

    public void eliminarAnuncio(
            Integer materiaId,
            Long anuncioId
    ) {

        validarMateria(materiaId);

        int eliminados = jdbc.update(
                """
                DELETE FROM public.anuncios_materia
                WHERE id = ? AND materia_id = ?
                """,
                anuncioId,
                materiaId
        );

        if (eliminados == 0) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Anuncio no encontrado"
            );
        }
    }

    // ==========================
    // LISTAR DOCUMENTOS
    // ==========================

    public List<DocumentoMateria> listarDocumentos(
            Integer materiaId
    ) {

        validarMateria(materiaId);

        return jdbc.query(
                """
                SELECT d.id,
                       d.materia_id,
                       d.autor_id,
                       d.nombre,
                       d.tamano_bytes,
                       d.fecha,
                       CONCAT_WS(' ', u.nombre, u.apellido) AS autor
                FROM public.documentos_materia d
                JOIN public.usuarios u
                    ON u.id = d.autor_id
                WHERE d.materia_id = ?
                ORDER BY d.id DESC
                """,
                (rs, row) -> new DocumentoMateria(
                        rs.getLong("id"),
                        rs.getInt("materia_id"),
                        rs.getLong("autor_id"),
                        rs.getString("autor"),
                        rs.getString("nombre"),
                        rs.getLong("tamano_bytes"),
                        rs.getObject(
                                "fecha",
                                OffsetDateTime.class
                        )
                ),
                materiaId
        );
    }

    // ==========================
    // SUBIR DOCUMENTO
    // ==========================

    public Long subirDocumento(
            Integer materiaId,
            Long autorId,
            MultipartFile archivo
    ) {

        validarMateria(materiaId);

        if (archivo == null || archivo.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes seleccionar un archivo"
            );
        }

        if (archivo.getSize() > MAX_ARCHIVO) {

            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "El archivo no puede superar 5 MB"
            );
        }

        String nombre = archivo.getOriginalFilename();

        if (nombre == null || nombre.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nombre de archivo inválido"
            );
        }

        nombre = nombre.replace('\\', '/');

        nombre = nombre.substring(
                nombre.lastIndexOf('/') + 1
        ).trim();

        if (
                nombre.isBlank() ||
                        nombre.length() > 180 ||
                        nombre.chars().anyMatch(Character::isISOControl)
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nombre de archivo inválido"
            );
        }

        int posicion = nombre.lastIndexOf('.');

        if (posicion <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El archivo debe tener una extensión válida"
            );
        }

        String extension = nombre
                .substring(posicion + 1)
                .toLowerCase(Locale.ROOT);

        if (!EXTENSIONES.contains(extension)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo de archivo no permitido"
            );
        }

        byte[] contenido;

        try {

            contenido = archivo.getBytes();

        } catch (IOException e) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo leer el archivo"
            );
        }

        if (
                contenido.length == 0 ||
                        contenido.length > MAX_ARCHIVO
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tamaño de archivo inválido"
            );
        }

        return jdbc.queryForObject(
                """
                INSERT INTO public.documentos_materia
                (materia_id, autor_id, nombre,
                 tamano_bytes, contenido)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                materiaId,
                autorId,
                nombre,
                (long) contenido.length,
                contenido
        );
    }

    // ==========================
    // DESCARGAR DOCUMENTO
    // ==========================

    public ArchivoDescarga descargarDocumento(
            Integer materiaId,
            Long documentoId
    ) {

        validarMateria(materiaId);

        return jdbc.query(
                """
                SELECT nombre, contenido
                FROM public.documentos_materia
                WHERE id = ? AND materia_id = ?
                """,
                (rs, row) -> new ArchivoDescarga(
                        rs.getString("nombre"),
                        rs.getBytes("contenido")
                ),
                documentoId,
                materiaId
        ).stream().findFirst().orElseThrow(() ->

                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Documento no encontrado"
                )
        );
    }

    // ==========================
    // ELIMINAR DOCUMENTO
    // ==========================

    public void eliminarDocumento(
            Integer materiaId,
            Long documentoId
    ) {

        validarMateria(materiaId);

        int eliminados = jdbc.update(
                """
                DELETE FROM public.documentos_materia
                WHERE id = ? AND materia_id = ?
                """,
                documentoId,
                materiaId
        );

        if (eliminados == 0) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Documento no encontrado"
            );
        }
    }

    // ==========================
    // VALIDACIONES
    // ==========================

    private void validarMateria(Integer materiaId) {

        if (
                materiaId == null ||
                        materiaId < 1 ||
                        materiaId > 5
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Materia inválida"
            );
        }
    }

    private void validarAnuncio(
            String titulo,
            String detalle
    ) {

        if (
                titulo == null ||
                        titulo.trim().length() < 3 ||
                        titulo.trim().length() > 100
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Título inválido"
            );
        }

        if (
                detalle == null ||
                        detalle.isBlank() ||
                        detalle.trim().length() > 2000
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Detalle inválido"
            );
        }
    }

    // ==========================
    // MODELOS DE RESPUESTA
    // ==========================

    public record AnuncioMateria(
            Long id,
            int materiaId,
            Long autorId,
            String autor,
            String titulo,
            String detalle,
            OffsetDateTime fecha
    ) {}

    public record DocumentoMateria(
            Long id,
            int materiaId,
            Long autorId,
            String autor,
            String nombre,
            long tamanoBytes,
            OffsetDateTime fecha
    ) {}

    public record ArchivoDescarga(
            String nombre,
            byte[] contenido
    ) {}
}