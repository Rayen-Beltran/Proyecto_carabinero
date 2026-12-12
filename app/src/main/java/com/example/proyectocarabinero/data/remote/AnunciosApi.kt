package com.example.proyectocarabinero.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class Anuncio(
    val id: Long? = null,
    val titulo: String,
    val contenido: String,
    val fecha: String? = null
)

interface AnunciosApi {

    @GET("api/anuncios")
    suspend fun listar(): List<Anuncio>

    @POST("api/anuncios")
    suspend fun crear(@Body a: Anuncio): Anuncio

    @PUT("api/anuncios/{id}")
    suspend fun editar(
        @Path("id") id: Long,
        @Body a: Anuncio
    ): Anuncio

    @DELETE("api/anuncios/{id}")
    suspend fun eliminar(
        @Path("id") id: Long
    ): retrofit2.Response<Unit>
}

object Net {

    val anuncios: AnunciosApi = Retrofit.Builder()
        .baseUrl("https://proyecto-carabinero.onrender.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AnunciosApi::class.java)
}