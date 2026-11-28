package com.example.proyectocarabinero.viewmodel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectocarabinero.data.evaluacionesAcademicas
import com.example.proyectocarabinero.data.remote.FeriadosNet
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

data class EventoCalendario(
    val fecha: String,
    val titulo: String,
    val descripcion: String,
    val detalle: String,
    val esFeriado: Boolean
)

class CalendarioViewModel : ViewModel() {

    var feriados by mutableStateOf(
        emptyList<EventoCalendario>()
    )
        private set

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var filtro by mutableStateOf("Todos")
        private set

    val evaluaciones = evaluacionesAcademicas.map {
        EventoCalendario(
            fecha = it.fecha,
            titulo = it.materia,
            descripcion = "${it.tipo} | ${it.hora}",
            detalle = it.sala,
            esFeriado = false
        )
    }

    val eventos: List<EventoCalendario>
        get() {
            val lista = when (filtro) {
                "Evaluaciones" -> evaluaciones
                "Feriados" -> feriados
                else -> evaluaciones + feriados
            }

            return lista
                .filter { it.fecha.startsWith("2026-12") }
                .sortedBy { it.fecha }
        }

    init {
        cargarFeriados()
    }

    fun cambiarFiltro(nuevoFiltro: String) {
        filtro = nuevoFiltro
    }

    fun cargarFeriados() {

        if (cargando) return

        viewModelScope.launch {

            cargando = true
            error = null

            try {

                feriados = FeriadosNet.api
                    .obtenerFeriados(2026)
                    .map {
                        EventoCalendario(
                            fecha = it.date,
                            titulo = it.localName,
                            descripcion = "Feriado en Chile",
                            detalle = "API externa Nager.Date",
                            esFeriado = true
                        )
                    }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                error = "No se pudieron cargar los feriados"

                android.util.Log.e(
                    "CALENDARIO",
                    "Error al cargar feriados",
                    e
                )

            } finally {

                cargando = false
            }
        }
    }
}