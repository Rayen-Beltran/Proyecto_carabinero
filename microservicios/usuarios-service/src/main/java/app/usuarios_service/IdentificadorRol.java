package app.usuarios_service;

import java.util.Locale;

public final class IdentificadorRol {

    private IdentificadorRol() {
    }

    public static Rol identificar(String correo) {

        if (correo == null || correo.isBlank()) {
            throw new IllegalArgumentException(
                    "El correo es obligatorio"
            );
        }

        correo = correo.trim().toLowerCase(Locale.ROOT);

        if (!correo.matches("^[^@\\s]+@[^@\\s]+$")) {
            throw new IllegalArgumentException(
                    "El formato del correo no es válido"
            );
        }

        // ADMINISTRADOR EXCLUSIVO
        if (correo.equals("rayen@admin.cl")) {
            return Rol.ADMINISTRADOR;
        }

        // ALUMNOS
        if (correo.endsWith("@alumno.cl")) {
            return Rol.ALUMNO;
        }

        // PROFESORES
        if (correo.endsWith("@profe.cl")) {
            return Rol.PROFESOR;
        }

        throw new IllegalArgumentException(
                "El correo ingresado no está autorizado"
        );
    }
}