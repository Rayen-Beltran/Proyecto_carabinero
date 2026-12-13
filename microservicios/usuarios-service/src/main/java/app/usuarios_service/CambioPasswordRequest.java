package app.usuarios_service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambioPasswordRequest(

        @NotBlank(message = "Ingrese su contraseña actual")
        String passwordActual,

        @NotBlank(message = "Ingrese su nueva contraseña")
        @Size(min = 12, max = 72,
                message = "La contraseña debe tener entre 12 y 72 caracteres")
        String passwordNueva

) {
}