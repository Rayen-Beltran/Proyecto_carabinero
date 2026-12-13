package com.example.proyectocarabinero.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

data class LoginRequest(
    val correo: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val id: Long,
    val nombre: String,
    val apellido: String?,
    val correo: String,
    val rol: String,
    val cambiarPassword: Boolean
)

data class CambioPasswordRequest(
    val passwordActual: String,
    val passwordNueva: String
)

data class PerfilResponse(
    val id: Long,
    val nombre: String,
    val apellido: String?,
    val correo: String,
    val rol: String,
    val cambiarPassword: Boolean
)

interface UsuariosApi {

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): LoginResponse

    @GET("api/auth/me")
    suspend fun perfil(
        @Header("Authorization") token: String
    ): PerfilResponse

    @POST("api/auth/cambiar-password")
    suspend fun cambiarPassword(
        @Header("Authorization") token: String,
        @Body request: CambioPasswordRequest
    ): LoginResponse
}

object UsuariosNet {

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    val usuarios: UsuariosApi = Retrofit.Builder()
        .baseUrl("https://carabinero-usuarios.onrender.com/")
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(UsuariosApi::class.java)
}