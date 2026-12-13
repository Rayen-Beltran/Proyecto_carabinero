package app.usuarios_service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/materias/{materiaId}")
public class MateriaController {

    private final MateriaService service;

    public MateriaController(
            MateriaService service
    ) {

        this.service = service;
    }

    // ==========================
    // LISTAR ANUNCIOS
    // ==========================

    @GetMapping("/anuncios")
    @PreAuthorize(
            "hasAnyRole('ALUMNO','PROFESOR','ADMINISTRADOR')"
    )
    public List<MateriaService.AnuncioMateria> listarAnuncios(
            @PathVariable Integer materiaId
    ) {

        return service.listarAnuncios(materiaId);
    }

    // ==========================
    // CREAR ANUNCIO
    // ==========================

    @PostMapping("/anuncios")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(
            "hasAnyRole('PROFESOR','ADMINISTRADOR')"
    )
    public Map<String, Long> crearAnuncio(
            @PathVariable Integer materiaId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AnuncioRequest request
    ) {

        Long autorId = Long.valueOf(
                jwt.getSubject()
        );

        Long id = service.crearAnuncio(
                materiaId,
                autorId,
                request.titulo(),
                request.detalle()
        );

        return Map.of("id", id);
    }

    // ==========================
    // EDITAR ANUNCIO
    // ==========================

    @PutMapping("/anuncios/{anuncioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(
            "hasAnyRole('PROFESOR','ADMINISTRADOR')"
    )
    public void editarAnuncio(
            @PathVariable Integer materiaId,
            @PathVariable Long anuncioId,
            @Valid @RequestBody AnuncioRequest request
    ) {

        service.editarAnuncio(
                materiaId,
                anuncioId,
                request.titulo(),
                request.detalle()
        );
    }

    // ==========================
    // ELIMINAR ANUNCIO
    // ==========================

    @DeleteMapping("/anuncios/{anuncioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(
            "hasAnyRole('PROFESOR','ADMINISTRADOR')"
    )
    public void eliminarAnuncio(
            @PathVariable Integer materiaId,
            @PathVariable Long anuncioId
    ) {

        service.eliminarAnuncio(
                materiaId,
                anuncioId
        );
    }

    // ==========================
    // LISTAR DOCUMENTOS
    // ==========================

    @GetMapping("/documentos")
    @PreAuthorize(
            "hasAnyRole('ALUMNO','PROFESOR','ADMINISTRADOR')"
    )
    public List<MateriaService.DocumentoMateria> listarDocumentos(
            @PathVariable Integer materiaId
    ) {

        return service.listarDocumentos(
                materiaId
        );
    }

    // ==========================
    // SUBIR DOCUMENTO
    // ==========================

    @PostMapping(
            value = "/documentos",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(
            "hasAnyRole('PROFESOR','ADMINISTRADOR')"
    )
    public Map<String, Long> subirDocumento(
            @PathVariable Integer materiaId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("archivo") MultipartFile archivo
    ) {

        Long autorId = Long.valueOf(
                jwt.getSubject()
        );

        Long id = service.subirDocumento(
                materiaId,
                autorId,
                archivo
        );

        return Map.of("id", id);
    }

    // ==========================
    // DESCARGAR DOCUMENTO
    // ==========================

    @GetMapping("/documentos/{documentoId}/descargar")
    @PreAuthorize(
            "hasAnyRole('ALUMNO','PROFESOR','ADMINISTRADOR')"
    )
    public ResponseEntity<byte[]> descargarDocumento(
            @PathVariable Integer materiaId,
            @PathVariable Long documentoId
    ) {

        MateriaService.ArchivoDescarga archivo =
                service.descargarDocumento(
                        materiaId,
                        documentoId
                );

        String disposition = ContentDisposition
                .attachment()
                .filename(
                        archivo.nombre(),
                        StandardCharsets.UTF_8
                )
                .build()
                .toString();

        return ResponseEntity.ok()

                .contentType(
                        MediaType.APPLICATION_OCTET_STREAM
                )

                .contentLength(
                        archivo.contenido().length
                )

                .cacheControl(
                        CacheControl.noStore()
                )

                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition
                )

                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )

                .body(
                        archivo.contenido()
                );
    }

    // ==========================
    // ELIMINAR DOCUMENTO
    // ==========================

    @DeleteMapping("/documentos/{documentoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(
            "hasAnyRole('PROFESOR','ADMINISTRADOR')"
    )
    public void eliminarDocumento(
            @PathVariable Integer materiaId,
            @PathVariable Long documentoId
    ) {

        service.eliminarDocumento(
                materiaId,
                documentoId
        );
    }

    // ==========================
    // DTO ANUNCIO
    // ==========================

    public record AnuncioRequest(

            @NotBlank
            @Size(min = 3, max = 100)
            String titulo,

            @NotBlank
            @Size(max = 2000)
            String detalle

    ) {}
}