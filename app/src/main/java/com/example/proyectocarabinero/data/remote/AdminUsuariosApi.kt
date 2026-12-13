package com.example.proyectocarabinero.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

data class UsuarioAdmin(
    val id: Long,
    val nombre: String,
    val apellido: String?,
    val correo: String,
    val rol: String,
    val activo: Boolean,
    val cambiarPassword: Boolean
)

data class CrearUsuarioRequest(
    val nombre: String,
    val apellido: String,
    val rol: String
)

data class EditarUsuarioRequest(
    val nombre: String,
    val apellido: String
)

data class EstadoUsuarioRequest(
    val activo: Boolean
)

data class UsuarioCreadoResponse(
    val usuario: UsuarioAdmin,
    val passwordTemporal: String
)

interface AdminUsuariosApi {

    @GET("api/admin/usuarios")
    suspend fun listar(
        @Header("Authorization") token: String
    ): List<UsuarioAdmin>

    @GET("api/admin/usuarios/{id}")
    suspend fun buscar(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): UsuarioAdmin

    @POST("api/admin/usuarios")
    suspend fun crear(
        @Header("Authorization") token: String,
        @Body request: CrearUsuarioRequest
    ): UsuarioCreadoResponse

    @PUT("api/admin/usuarios/{id}")
    suspend fun editar(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body request: EditarUsuarioRequest
    ): UsuarioAdmin

    @PATCH("api/admin/usuarios/{id}/estado")
    suspend fun cambiarEstado(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body request: EstadoUsuarioRequest
    ): UsuarioAdmin

    @POST("api/admin/usuarios/{id}/restablecer-password")
    suspend fun restablecerPassword(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): UsuarioCreadoResponse
}

object AdminUsuariosNet {

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    val usuarios: AdminUsuariosApi = Retrofit.Builder()
        .baseUrl("https://carabinero-usuarios.onrender.com/")
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AdminUsuariosApi::class.java)
}