package com.example.proyectocarabinero.data

import com.example.proyectocarabinero.data.remote.*

class UsuariosRepository(
    private val api: UsuariosApi = UsuariosNet.usuarios
) {

    suspend fun login(
        correo: String,
        password: String
    ): LoginResponse {

        return api.login(
            LoginRequest(
                correo = correo.trim(),
                password = password
            )
        )
    }

    suspend fun obtenerPerfil(
        token: String
    ): PerfilResponse {

        return api.perfil("Bearer $token")
    }

    suspend fun cambiarPassword(
        token: String,
        passwordActual: String,
        passwordNueva: String
    ): LoginResponse {

        return api.cambiarPassword(
            "Bearer $token",
            CambioPasswordRequest(
                passwordActual = passwordActual,
                passwordNueva = passwordNueva
            )
        )
    }
}