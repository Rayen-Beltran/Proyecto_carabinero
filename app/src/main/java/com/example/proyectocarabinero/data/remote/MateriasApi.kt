package com.example.proyectocarabinero.data.remote

import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.ResponseBody

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

import java.util.concurrent.TimeUnit

data class AnuncioMateriaRemoto(
    val id: Long,
    val materiaId: Int,
    val autorId: Long,
    val autor: String,
    val titulo: String,
    val detalle: String,
    val fecha: String
)

data class DocumentoMateriaRemoto(
    val id: Long,
    val materiaId: Int,
    val autorId: Long,
    val autor: String,
    val nombre: String,
    val tamanoBytes: Long,
    val fecha: String
)

data class AnuncioMateriaRequest(
    val titulo: String,
    val detalle: String
)

data class ContenidoCreado(
    val id: Long
)

interface MateriasApi {

    // ANUNCIOS

    @GET("api/materias/{materiaId}/anuncios")
    suspend fun listarAnuncios(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int
    ): List<AnuncioMateriaRemoto>

    @POST("api/materias/{materiaId}/anuncios")
    suspend fun crearAnuncio(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int,
        @Body request: AnuncioMateriaRequest
    ): ContenidoCreado

    @PUT("api/materias/{materiaId}/anuncios/{anuncioId}")
    suspend fun editarAnuncio(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int,
        @Path("anuncioId") anuncioId: Long,
        @Body request: AnuncioMateriaRequest
    ): Response<Unit>

    @DELETE("api/materias/{materiaId}/anuncios/{anuncioId}")
    suspend fun eliminarAnuncio(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int,
        @Path("anuncioId") anuncioId: Long
    ): Response<Unit>

    // DOCUMENTOS

    @GET("api/materias/{materiaId}/documentos")
    suspend fun listarDocumentos(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int
    ): List<DocumentoMateriaRemoto>

    @Multipart
    @POST("api/materias/{materiaId}/documentos")
    suspend fun subirDocumento(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int,
        @Part archivo: MultipartBody.Part
    ): ContenidoCreado

    @Streaming
    @GET("api/materias/{materiaId}/documentos/{documentoId}/descargar")
    suspend fun descargarDocumento(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int,
        @Path("documentoId") documentoId: Long
    ): ResponseBody

    @DELETE("api/materias/{materiaId}/documentos/{documentoId}")
    suspend fun eliminarDocumento(
        @Header("Authorization") token: String,
        @Path("materiaId") materiaId: Int,
        @Path("documentoId") documentoId: Long
    ): Response<Unit>
}

object MateriasNet {

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()

    val api: MateriasApi = Retrofit.Builder()
        .baseUrl("https://carabinero-usuarios.onrender.com/")
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(MateriasApi::class.java)
}