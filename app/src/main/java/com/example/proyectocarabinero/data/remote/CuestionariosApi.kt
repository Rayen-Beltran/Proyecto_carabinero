package com.example.proyectocarabinero.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.Response
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

data class ResumenCuestionario(
    val id: Long,
    val materiaId: Int,
    val profesorId: Long,
    val titulo: String,
    val cantidadPreguntas: Int,
    val puntajeMaximo: Int
)

data class PreguntaRemota(
    val id: Long,
    val enunciado: String,
    val opciones: List<String>,
    val puntos: Int
)

data class DetalleCuestionario(
    val id: Long,
    val titulo: String,
    val preguntas: List<PreguntaRemota>,
    val puntajeMaximo: Int
)

data class CrearPreguntaRequest(
    val enunciado: String,
    val opciones: List<String>,
    val correctaIndex: Int,
    val puntos: Int
)

data class CrearCuestionarioRequest(
    val materiaId: Int,
    val titulo: String,
    val preguntas: List<CrearPreguntaRequest>
)

data class CuestionarioCreado(
    val id: Long
)

data class RespuestaCuestionarioRequest(
    val preguntaId: Long,
    val alternativa: Int
)

data class ResolverCuestionarioRequest(
    val respuestas: List<RespuestaCuestionarioRequest>
)

data class ResultadoCuestionario(
    val intentoId: Long,
    val puntajeObtenido: Int,
    val puntajeMaximo: Int
)

data class MiResultado(
    val id: Long,

    @SerializedName("cuestionario_id")
    val cuestionarioId: Long,

    val titulo: String,

    @SerializedName("materia_id")
    val materiaId: Int,

    @SerializedName("puntaje_obtenido")
    val puntajeObtenido: Int,

    @SerializedName("puntaje_maximo")
    val puntajeMaximo: Int
)

data class ResultadoAlumno(
    val id: Long,

    @SerializedName("alumno_id")
    val alumnoId: Long,

    val nombre: String,
    val apellido: String?,
    val correo: String,

    @SerializedName("puntaje_obtenido")
    val puntajeObtenido: Int,

    @SerializedName("puntaje_maximo")
    val puntajeMaximo: Int
)

interface CuestionariosApi {

    @GET("api/cuestionarios")
    suspend fun listar(
        @Header("Authorization") token: String,
        @Query("materiaId") materiaId: Int
    ): List<ResumenCuestionario>

    @GET("api/cuestionarios/{id}")
    suspend fun obtener(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): DetalleCuestionario

    @POST("api/cuestionarios")
    suspend fun crear(
        @Header("Authorization") token: String,
        @Body request: CrearCuestionarioRequest
    ): CuestionarioCreado

    // OBTENER PARA EDITAR

    @GET("api/cuestionarios/{id}/editar")
    suspend fun obtenerParaEditar(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): CrearCuestionarioRequest

    // EDITAR

    @PUT("api/cuestionarios/{id}")
    suspend fun editar(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body request: CrearCuestionarioRequest
    ): Response<Unit>

    // ELIMINAR

    @DELETE("api/cuestionarios/{id}")
    suspend fun eliminar(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): Response<Unit>

    @POST("api/cuestionarios/{id}/intentos")
    suspend fun resolver(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body request: ResolverCuestionarioRequest
    ): ResultadoCuestionario

    @GET("api/cuestionarios/mis-resultados")
    suspend fun misResultados(
        @Header("Authorization") token: String
    ): List<MiResultado>

    @GET("api/cuestionarios/{id}/resultados")
    suspend fun resultadosAlumnos(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): List<ResultadoAlumno>
}

object CuestionariosNet {

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    val api: CuestionariosApi = Retrofit.Builder()
        .baseUrl("https://carabinero-usuarios.onrender.com/")
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(CuestionariosApi::class.java)
}