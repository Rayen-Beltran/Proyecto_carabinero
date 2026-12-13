package com.example.proyectocarabinero.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.Response
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

data class Anuncio(
    val id: Long? = null,
    val titulo: String,
    val contenido: String,
    val fecha: String? = null
)

interface AnunciosApi {

    @GET("api/anuncios")
    suspend fun listar(
        @Header("Authorization") token: String
    ): List<Anuncio>

    @POST("api/anuncios")
    suspend fun crear(
        @Header("Authorization") token: String,
        @Body a: Anuncio
    ): Anuncio

    @PUT("api/anuncios/{id}")
    suspend fun editar(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body a: Anuncio
    ): Anuncio

    @DELETE("api/anuncios/{id}")
    suspend fun eliminar(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): Response<Unit>
}

object Net {

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    val anuncios: AnunciosApi = Retrofit.Builder()
        .baseUrl("https://proyecto-carabinero.onrender.com/")
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AnunciosApi::class.java)
}