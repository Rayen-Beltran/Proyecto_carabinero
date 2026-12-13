package com.example.proyectocarabinero.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectocarabinero.data.remote.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class CuestionarioEnEdicion(
    val id: Long,
    val datos: CrearCuestionarioRequest
)

class CuestionariosViewModel(
    private val api: CuestionariosApi = CuestionariosNet.api
) : ViewModel() {

    var cuestionarios by mutableStateOf<List<ResumenCuestionario>>(emptyList())
        private set

    var detalle by mutableStateOf<DetalleCuestionario?>(null)
        private set

    var edicion by mutableStateOf<CuestionarioEnEdicion?>(null)
        private set

    var resultado by mutableStateOf<ResultadoCuestionario?>(null)
        private set

    var historial by mutableStateOf<List<MiResultado>?>(null)
        private set

    var resultadosAlumnos by mutableStateOf<List<ResultadoAlumno>?>(null)
        private set

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var mensaje by mutableStateOf<String?>(null)
        private set

    var publicado by mutableStateOf(false)
        private set

    var sesionVencida by mutableStateOf(false)
        private set

    // ==========================
    // CARGAR CUESTIONARIOS
    // ==========================

    fun cargar(token: String, materiaId: Int) {

        ejecutar {

            cuestionarios = api.listar(
                "Bearer $token",
                materiaId
            )
        }
    }

    // ==========================
    // CREAR CUESTIONARIO
    // ==========================

    fun crear(
        token: String,
        request: CrearCuestionarioRequest,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "Solo los profesores pueden crear cuestionarios"
            return
        }

        ejecutar {

            api.crear(
                "Bearer $token",
                request
            )

            publicado = true
            mensaje = "Cuestionario publicado correctamente"

            cuestionarios = api.listar(
                "Bearer $token",
                request.materiaId
            )
        }
    }

    // ==========================
    // OBTENER PARA EDITAR
    // ==========================

    fun abrirEdicion(
        token: String,
        id: Long,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "No puedes editar este cuestionario"
            return
        }

        ejecutar {

            val datos = api.obtenerParaEditar(
                "Bearer $token",
                id
            )

            edicion = CuestionarioEnEdicion(
                id = id,
                datos = datos
            )
        }
    }

    // ==========================
    // GUARDAR EDICION
    // ==========================

    fun editar(
        token: String,
        id: Long,
        request: CrearCuestionarioRequest,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "No tienes permisos para editar"
            return
        }

        ejecutar {

            val respuesta = api.editar(
                "Bearer $token",
                id,
                request
            )

            if (!respuesta.isSuccessful) {
                throw HttpException(respuesta)
            }

            edicion = null
            mensaje = "Cuestionario actualizado correctamente"

            cuestionarios = api.listar(
                "Bearer $token",
                request.materiaId
            )
        }
    }

    // ==========================
    // ELIMINAR CUESTIONARIO
    // ==========================

    fun eliminar(
        token: String,
        id: Long,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "No tienes permisos para eliminar"
            return
        }

        ejecutar {

            val respuesta = api.eliminar(
                "Bearer $token",
                id
            )

            if (!respuesta.isSuccessful) {
                throw HttpException(respuesta)
            }

            cuestionarios = cuestionarios.filterNot {
                it.id == id
            }

            mensaje = "Cuestionario eliminado correctamente"
        }
    }

    // ==========================
    // ABRIR CUESTIONARIO
    // ==========================

    fun abrir(
        token: String,
        id: Long,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "Solo los alumnos pueden responder"
            return
        }

        ejecutar {

            resultado = null

            detalle = api.obtener(
                "Bearer $token",
                id
            )
        }
    }

    // ==========================
    // RESOLVER CUESTIONARIO
    // ==========================

    fun resolver(
        token: String,
        respuestas: Map<Long, Int>,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "No tienes permisos para responder"
            return
        }

        val quiz = detalle ?: return

        if (resultado != null) return

        if (
            respuestas.keys != quiz.preguntas.map { it.id }.toSet() ||
            quiz.preguntas.any { pregunta ->

                val alternativa = respuestas[pregunta.id]

                alternativa == null ||
                        alternativa !in pregunta.opciones.indices
            }
        ) {

            error = "Debes responder todas las preguntas"
            return
        }

        val request = ResolverCuestionarioRequest(

            respuestas = respuestas.map { (id, alternativa) ->

                RespuestaCuestionarioRequest(
                    preguntaId = id,
                    alternativa = alternativa
                )
            }
        )

        ejecutar {

            resultado = api.resolver(
                "Bearer $token",
                quiz.id,
                request
            )
        }
    }

    // ==========================
    // RESULTADOS PERSONALES
    // ==========================

    fun cargarMisResultados(
        token: String,
        materiaId: Int,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "No tienes permisos para consultar estos resultados"
            return
        }

        ejecutar {

            historial = api.misResultados(
                "Bearer $token"
            ).filter {
                it.materiaId == materiaId
            }
        }
    }

    // ==========================
    // RESULTADOS DE ALUMNOS
    // ==========================

    fun cargarResultadosAlumnos(
        token: String,
        id: Long,
        autorizado: Boolean
    ) {

        if (!autorizado) {
            error = "No tienes permisos para consultar resultados"
            return
        }

        ejecutar {

            resultadosAlumnos = api.resultadosAlumnos(
                "Bearer $token",
                id
            )
        }
    }

    // ==========================
    // CERRAR VENTANAS
    // ==========================

    fun cerrarCuestionario() {

        if (cargando) return

        detalle = null
        resultado = null
        error = null
    }

    fun cerrarEdicion() {

        if (cargando) return

        edicion = null
        error = null
    }

    fun cerrarHistorial() {
        historial = null
    }

    fun cerrarResultadosAlumnos() {
        resultadosAlumnos = null
    }

    fun limpiarPublicado() {
        publicado = false
    }

    fun limpiarMensaje() {
        mensaje = null
    }

    fun limpiarError() {
        error = null
    }

    // ==========================
    // CONTROL DE SOLICITUDES
    // ==========================

    private fun ejecutar(
        accion: suspend () -> Unit
    ) {

        if (cargando || sesionVencida) return

        cargando = true
        error = null
        mensaje = null

        viewModelScope.launch {

            try {

                accion()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                error = when (e) {

                    is HttpException -> when (e.code()) {

                        400 -> "Revisa los datos ingresados o vuelve a abrir el cuestionario"

                        401 -> {

                            cuestionarios = emptyList()
                            detalle = null
                            edicion = null
                            resultado = null
                            historial = null
                            resultadosAlumnos = null

                            sesionVencida = true

                            "Tu sesión ha vencido"
                        }

                        403 -> "No tienes permisos para realizar esta acción"

                        404 -> "El cuestionario no está disponible"

                        409 -> "No se puede modificar o eliminar un cuestionario que ya tiene respuestas de alumnos"

                        429 -> "Demasiadas solicitudes"

                        503 -> "Servidor temporalmente no disponible"

                        else -> "Error del servidor: ${e.code()}"
                    }

                    is IOException ->
                        "No se pudo conectar con el servidor"

                    else ->
                        "No se pudo completar la operación"
                }

            } finally {

                cargando = false
            }
        }
    }
}