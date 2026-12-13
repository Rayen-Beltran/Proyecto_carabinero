package com.example.proyectocarabinero.data

import com.example.proyectocarabinero.data.remote.*

class AdminUsuariosRepository(
    private val api: AdminUsuariosApi = AdminUsuariosNet.usuarios
) {

    suspend fun listar(token: String): List<UsuarioAdmin> {
        return api.listar("Bearer $token")
    }

    suspend fun buscar(
        token: String,
        id: Long
    ): UsuarioAdmin {
        return api.buscar("Bearer $token", id)
    }

    suspend fun crear(
        token: String,
        nombre: String,
        apellido: String,
        rol: RolUsuario
    ): UsuarioCreadoResponse {

        return api.crear(
            "Bearer $token",
            CrearUsuarioRequest(
                nombre.trim(),
                apellido.trim(),
                rol.name
            )
        )
    }

    suspend fun editar(
        token: String,
        id: Long,
        nombre: String,
        apellido: String
    ): UsuarioAdmin {

        return api.editar(
            "Bearer $token",
            id,
            EditarUsuarioRequest(
                nombre.trim(),
                apellido.trim()
            )
        )
    }

    suspend fun cambiarEstado(
        token: String,
        id: Long,
        activo: Boolean
    ): UsuarioAdmin {

        return api.cambiarEstado(
            "Bearer $token",
            id,
            EstadoUsuarioRequest(activo)
        )
    }

    suspend fun restablecerPassword(
        token: String,
        id: Long
    ): UsuarioCreadoResponse {

        return api.restablecerPassword(
            "Bearer $token",
            id
        )
    }
}