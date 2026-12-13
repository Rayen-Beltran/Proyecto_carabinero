package com.example.proyectocarabinero.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.proyectocarabinero.data.remote.Anuncio
import com.example.proyectocarabinero.data.remote.AnunciosApi
import com.example.proyectocarabinero.data.remote.Net

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import retrofit2.HttpException
import java.io.IOException

class AnunciosViewModel(
    private val api: AnunciosApi = Net.anuncios
) : ViewModel() {

    var anuncios by mutableStateOf<List<Anuncio>>(emptyList())
        private set

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var mensaje by mutableStateOf<String?>(null)
        private set

    var sesionVencida by mutableStateOf(false)
        private set

    // ==========================
    // CARGAR ANUNCIOS
    // ==========================

    fun cargar(token: String) {

        ejecutar {

            anuncios = api.listar("Bearer $token")
        }
    }

    // ==========================
    // CREAR O EDITAR ANUNCIO
    // ==========================

    fun guardar(
        token: String,
        anuncio: Anuncio,
        autorizado: Boolean
    ) {

        if (!autorizado) {

            error = "No tienes permisos para gestionar anuncios"
            return
        }

        ejecutar {

            val id = anuncio.id

            val resultado = if (id == null) {

                api.crear(
                    "Bearer $token",
                    anuncio
                )

            } else {

                api.editar(
                    "Bearer $token",
                    id,
                    anuncio
                )
            }

            anuncios = if (id == null) {

                anuncios + resultado

            } else {

                anuncios.map {

                    if (it.id == id) {
                        resultado
                    } else {
                        it
                    }
                }
            }

            mensaje = if (id == null) {

                "Anuncio publicado correctamente"

            } else {

                "Anuncio actualizado"
            }
        }
    }

    // ==========================
    // ELIMINAR ANUNCIO
    // ==========================

    fun eliminar(
        token: String,
        id: Long,
        autorizado: Boolean
    ) {

        if (!autorizado) {

            error = "No tienes permisos para eliminar anuncios"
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

            anuncios = anuncios.filterNot {
                it.id == id
            }

            mensaje = "Anuncio eliminado correctamente"
        }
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

                        400 -> "Revisa los datos del anuncio"

                        401 -> {

                            anuncios = emptyList()
                            sesionVencida = true

                            "Tu sesión ha vencido"
                        }

                        403 -> "No tienes permisos para realizar esta acción"

                        404 -> "El anuncio no existe"

                        429 -> "Demasiadas solicitudes"

                        503 -> "El servidor no está disponible"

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

    fun limpiarMensaje() {

        mensaje = null
    }

    fun limpiarError() {

        error = null
    }
}