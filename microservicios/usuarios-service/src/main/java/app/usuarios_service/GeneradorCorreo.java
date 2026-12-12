package app.usuarios_service;

import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.Locale;

@Service
public class GeneradorCorreo {

    private final UsuarioRepository repository;

    public GeneradorCorreo(UsuarioRepository repository) {
        this.repository = repository;
    }

    public String generar(
            String nombre,
            String apellido,
            Rol rol
    ) {

        String nombreLimpio = limpiar(nombre);
        String apellidoLimpio = limpiar(apellido);

        if (nombreLimpio.length() < 2) {
            throw new IllegalArgumentException(
                    "El nombre debe tener al menos dos letras"
            );
        }

        if (apellidoLimpio.isEmpty()) {
            throw new IllegalArgumentException(
                    "El apellido es obligatorio"
            );
        }

        String dominio = switch (rol) {
            case ALUMNO -> "@alumno.cl";
            case PROFESOR -> "@profe.cl";

            default -> throw new IllegalArgumentException(
                    "No se puede generar un correo para este rol"
            );
        };

        String base = nombreLimpio.substring(0, 2)
                + apellidoLimpio;

        String correo = base + dominio;

        int contador = 2;

        while (repository.existsByCorreo(correo)) {
            correo = base + contador + dominio;
            contador++;
        }

        return correo;
    }

    private String limpiar(String texto) {

        if (texto == null) {
            return "";
        }

        return Normalizer.normalize(
                        texto,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z]", "");
    }
}