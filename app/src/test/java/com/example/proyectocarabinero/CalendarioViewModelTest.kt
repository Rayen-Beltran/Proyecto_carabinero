package com.example.proyectocarabinero

import com.example.proyectocarabinero.data.remote.Feriado
import com.example.proyectocarabinero.data.remote.FeriadosNet
import com.example.proyectocarabinero.viewmodel.CalendarioViewModel

import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarioViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun preparar() {

        Dispatchers.setMain(dispatcher)

        mockkObject(FeriadosNet)

        every { FeriadosNet.api } returns mockk()

        coEvery {
            FeriadosNet.api.obtenerFeriados(2026)
        } returns listOf(

            Feriado(
                "2026-12-08",
                "Inmaculada Concepción",
                "Immaculate Conception",
                "CL"
            ),

            Feriado(
                "2026-12-25",
                "Navidad",
                "Christmas Day",
                "CL"
            ),

            Feriado(
                "2026-09-18",
                "Fiestas Patrias",
                "Independence Day",
                "CL"
            )
        )
    }

    @After
    fun limpiar() {

        unmockkAll()

        Dispatchers.resetMain()
    }

    @Test
    fun filtroInicialEsTodos() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        assertEquals("Todos", vm.filtro)
    }

    @Test
    fun existenSeisEvaluaciones() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        assertEquals(6, vm.evaluaciones.size)
    }

    @Test
    fun cargaFeriadosCorrectamente() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        assertEquals(3, vm.feriados.size)

        assertNull(vm.error)

        assertFalse(vm.cargando)
    }

    @Test
    fun filtroEvaluacionesFunciona() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        vm.cambiarFiltro("Evaluaciones")

        assertEquals(6, vm.eventos.size)

        assertTrue(
            vm.eventos.all { !it.esFeriado }
        )
    }

    @Test
    fun filtroFeriadosFunciona() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        vm.cambiarFiltro("Feriados")

        assertEquals(2, vm.eventos.size)

        assertTrue(
            vm.eventos.all { it.esFeriado }
        )
    }

    @Test
    fun filtroTodosFunciona() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        vm.cambiarFiltro("Todos")

        assertEquals(8, vm.eventos.size)
    }

    @Test
    fun eventosOrdenadosPorFecha() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        val fechas = vm.eventos.map { it.fecha }

        assertEquals(
            fechas.sorted(),
            fechas
        )
    }

    @Test
    fun soloMuestraEventosDeDiciembre() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        assertTrue(
            vm.eventos.all {
                it.fecha.startsWith("2026-12")
            }
        )
    }

    @Test
    fun actualizarFeriadosFunciona() = runTest(dispatcher) {

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        vm.cargarFeriados()

        advanceUntilIdle()

        coVerify(exactly = 2) {
            FeriadosNet.api.obtenerFeriados(2026)
        }
    }

    @Test
    fun apiSinFeriados() = runTest(dispatcher) {

        coEvery {
            FeriadosNet.api.obtenerFeriados(2026)
        } returns emptyList()

        val vm = CalendarioViewModel()

        advanceUntilIdle()

        assertTrue(vm.feriados.isEmpty())

        assertEquals(6, vm.eventos.size)

        assertNull(vm.error)
    }
}