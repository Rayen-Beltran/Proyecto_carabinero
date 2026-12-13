package app.usuarios_service;

public record LoginResponse(

        String token,
        Long id,
        String nombre,
        String apellido,
        String correo,
        Rol rol,
        boolean cambiarPassword

) {
}