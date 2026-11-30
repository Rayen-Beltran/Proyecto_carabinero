package com.example.proyectocarabinero

import android.util.Log
import com.example.proyectocarabinero.data.remote.Anuncio
import com.example.proyectocarabinero.data.remote.AnunciosApi
import com.example.proyectocarabinero.data.remote.Net
import com.example.proyectocarabinero.viewmodel.AnunciosViewModel

import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*

import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AnunciosViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var api: AnunciosApi

    private val anuncio = Anuncio(
        id = 1L,
        titulo = "Evaluación académica",
        contenido = "Evaluación el próximo lunes",
        fecha = "2026-12-01"
    )

    @Before
    fun preparar() {

        Dispatchers.setMain(dispatcher)

        mockkObject(Net)

        mockkStatic(Log::class)

        every {
            Log.e(any<String>(), any<String>(), any<Throwable>())
        } returns 0

        api = mockk()

        every { Net.anuncios } returns api

        coEvery {
            api.listar()
        } returns listOf(anuncio)
    }

    @After
    fun limpiar() {

        unmockkAll()

        Dispatchers.resetMain()
    }

    @Test
    fun listarAnunciosCorrectamente() = runTest(dispatcher) {

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        assertEquals(1, vm.anuncios.size)
        assertEquals(anuncio, vm.anuncios.first())
        assertNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun listaVaciaDeAnuncios() = runTest(dispatcher) {

        coEvery {
            api.listar()
        } returns emptyList()

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        assertTrue(vm.anuncios.isEmpty())
        assertNull(vm.error)
    }

    @Test
    fun crearAnuncioCorrectamente() = runTest(dispatcher) {

        val nuevo = Anuncio(
            titulo = "Nuevo anuncio",
            contenido = "Contenido de prueba"
        )

        val guardado = nuevo.copy(id = 2L)

        coEvery {
            api.crear(nuevo)
        } returns guardado

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        coEvery {
            api.listar()
        } returns listOf(anuncio, guardado)

        vm.guardar(nuevo)

        advanceUntilIdle()

        coVerify(exactly = 1) {
            api.crear(nuevo)
        }

        assertEquals(2, vm.anuncios.size)
        assertTrue(vm.anuncios.contains(guardado))
        assertNull(vm.error)
    }

    @Test
    fun editarAnuncioCorrectamente() = runTest(dispatcher) {

        val editado = anuncio.copy(
            titulo = "Anuncio actualizado"
        )

        coEvery {
            api.editar(1L, editado)
        } returns editado

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        coEvery {
            api.listar()
        } returns listOf(editado)

        vm.guardar(editado)

        advanceUntilIdle()

        coVerify(exactly = 1) {
            api.editar(1L, editado)
        }

        assertEquals(
            "Anuncio actualizado",
            vm.anuncios.first().titulo
        )

        assertNull(vm.error)
    }

    @Test
    fun eliminarAnuncioCorrectamente() = runTest(dispatcher) {

        coEvery {
            api.eliminar(1L)
        } returns Response.success<Unit>(204, null)

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        coEvery {
            api.listar()
        } returns emptyList()

        vm.eliminar(1L)

        advanceUntilIdle()

        coVerify(exactly = 1) {
            api.eliminar(1L)
        }

        assertTrue(vm.anuncios.isEmpty())
        assertNull(vm.error)
    }

    @Test
    fun errorAlCargarAnuncios() = runTest(dispatcher) {

        coEvery {
            api.listar()
        } throws IOException("Sin conexión")

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        assertEquals(
            "No se pudo conectar con el servidor",
            vm.error
        )

        assertFalse(vm.cargando)
        assertTrue(vm.anuncios.isEmpty())
    }

    @Test
    fun errorAlCrearAnuncio() = runTest(dispatcher) {

        val nuevo = Anuncio(
            titulo = "Prueba",
            contenido = "Contenido"
        )

        coEvery {
            api.crear(nuevo)
        } throws IOException("Error del servidor")

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        vm.guardar(nuevo)

        advanceUntilIdle()

        assertEquals(
            "No se pudo guardar",
            vm.error
        )
    }

    @Test
    fun errorAlEditarAnuncio() = runTest(dispatcher) {

        val editado = anuncio.copy(
            titulo = "Nuevo título"
        )

        coEvery {
            api.editar(1L, editado)
        } throws IOException("Error del servidor")

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        vm.guardar(editado)

        advanceUntilIdle()

        assertEquals(
            "No se pudo guardar",
            vm.error
        )
    }

    @Test
    fun errorAlEliminarAnuncio() = runTest(dispatcher) {

        coEvery {
            api.eliminar(1L)
        } throws IOException("Error del servidor")

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        vm.eliminar(1L)

        advanceUntilIdle()

        assertEquals(
            "No se pudo eliminar",
            vm.error
        )
    }

    @Test
    fun actualizarListaDeAnuncios() = runTest(dispatcher) {

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        val segundo = Anuncio(
            id = 2L,
            titulo = "Segundo anuncio",
            contenido = "Contenido"
        )

        coEvery {
            api.listar()
        } returns listOf(anuncio, segundo)

        vm.cargar()

        advanceUntilIdle()

        assertEquals(2, vm.anuncios.size)

        coVerify(exactly = 2) {
            api.listar()
        }
    }

    @Test
    fun reintentarConexionCorrectamente() = runTest(dispatcher) {

        coEvery {
            api.listar()
        } throws IOException("Sin conexión")

        val vm = AnunciosViewModel()

        advanceUntilIdle()

        assertNotNull(vm.error)

        coEvery {
            api.listar()
        } returns listOf(anuncio)

        vm.cargar()

        advanceUntilIdle()

        assertNull(vm.error)
        assertEquals(1, vm.anuncios.size)
        assertFalse(vm.cargando)
    }

    @Test
    fun estadoDeCargaCorrecto() = runTest(dispatcher) {

        val respuesta =
            kotlinx.coroutines.CompletableDeferred<List<Anuncio>>()

        coEvery {
            api.listar()
        } coAnswers {
            respuesta.await()
        }

        val vm = AnunciosViewModel()

        runCurrent()

        assertTrue(vm.cargando)

        respuesta.complete(listOf(anuncio))

        advanceUntilIdle()

        assertFalse(vm.cargando)
        assertEquals(1, vm.anuncios.size)
    }
}