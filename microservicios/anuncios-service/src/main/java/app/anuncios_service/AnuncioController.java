package app.anuncios_service;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/anuncios")
public class AnuncioController {
    private final AnuncioRepository repo;

    public AnuncioController(AnuncioRepository repo) { this.repo = repo; }

    @GetMapping
    public List<Anuncio> listar() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Anuncio> obtener(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Anuncio crear(@Valid @RequestBody Anuncio a) {
        a.setId(null);
        return repo.save(a);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Anuncio> editar(@PathVariable Long id, @Valid @RequestBody Anuncio a) {
        return repo.findById(id).map(existente -> {
            existente.setTitulo(a.getTitulo());
            existente.setContenido(a.getContenido());
            return ResponseEntity.ok(repo.save(existente));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}