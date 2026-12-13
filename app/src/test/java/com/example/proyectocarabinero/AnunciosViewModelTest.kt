package com.example.proyectocarabinero

import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.AnunciosViewModel

import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*

import org.junit.*
import org.junit.Assert.*

import retrofit2.Response
import retrofit2.HttpException
import okhttp3.ResponseBody

import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AnunciosViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var api: AnunciosApi
    private lateinit var vm: AnunciosViewModel

    private val token = "token-prueba"
    private val bearer = "Bearer $token"

    private val anuncio = Anuncio(
        id = 1L,
        titulo = "Evaluación",
        contenido = "Contenido de prueba",
        fecha = "2026-12-01"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)

        api = mockk()
        vm = AnunciosViewModel(api)

        coEvery {
            api.listar(bearer)
        } returns listOf(anuncio)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    @Test
    fun estadoInicial() {
        assertTrue(vm.anuncios.isEmpty())
        assertFalse(vm.cargando)
        assertNull(vm.error)
    }

    @Test
    fun listarAnuncios() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        assertEquals(listOf(anuncio), vm.anuncios)
        assertFalse(vm.cargando)
        assertNull(vm.error)
    }

    @Test
    fun listaVacia() = runTest(dispatcher) {
        coEvery { api.listar(bearer) } returns emptyList()

        vm.cargar(token)
        advanceUntilIdle()

        assertTrue(vm.anuncios.isEmpty())
    }

    @Test
    fun crearAnuncio() = runTest(dispatcher) {
        val nuevo = anuncio.copy(id = null)
        val guardado = nuevo.copy(id = 2L)

        coEvery {
            api.crear(bearer, nuevo)
        } returns guardado

        vm.guardar(token, nuevo, true)
        advanceUntilIdle()

        assertEquals(guardado, vm.anuncios.first())
        assertNotNull(vm.mensaje)
    }

    @Test
    fun editarAnuncio() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        val editado = anuncio.copy(titulo = "Actualizado")

        coEvery {
            api.editar(bearer, 1L, editado)
        } returns editado

        vm.guardar(token, editado, true)
        advanceUntilIdle()

        assertEquals("Actualizado", vm.anuncios.first().titulo)
        assertNull(vm.error)
    }

    @Test
    fun eliminarAnuncio() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        coEvery {
            api.eliminar(bearer, 1L)
        } returns Response.success<Unit>(204, null)

        vm.eliminar(token, 1L, true)
        advanceUntilIdle()

        assertTrue(vm.anuncios.isEmpty())
        assertNotNull(vm.mensaje)
    }

    @Test
    fun alumnoNoPuedeCrear() = runTest(dispatcher) {
        vm.guardar(token, anuncio.copy(id = null), false)

        advanceUntilIdle()

        assertNotNull(vm.error)

        coVerify(exactly = 0) {
            api.crear(any(), any())
        }
    }

    @Test
    fun alumnoNoPuedeEditar() = runTest(dispatcher) {
        vm.guardar(token, anuncio, false)
        advanceUntilIdle()

        assertNotNull(vm.error)

        coVerify(exactly = 0) {
            api.editar(any(), any(), any())
        }
    }

    @Test
    fun alumnoNoPuedeEliminar() = runTest(dispatcher) {
        vm.eliminar(token, 1L, false)
        advanceUntilIdle()

        assertNotNull(vm.error)

        coVerify(exactly = 0) {
            api.eliminar(any(), any())
        }
    }

    @Test
    fun errorDeConexion() = runTest(dispatcher) {
        coEvery {
            api.listar(bearer)
        } throws IOException()

        vm.cargar(token)
        advanceUntilIdle()

        assertEquals(
            "No se pudo conectar con el servidor",
            vm.error
        )

        assertFalse(vm.cargando)
    }

    @Test
    fun sesionVencida() = runTest(dispatcher) {
        coEvery {
            api.listar(bearer)
        } throws HttpException(
            Response.error<Unit>(
                401,
                ResponseBody.create(null, "")
            )
        )

        vm.cargar(token)
        advanceUntilIdle()

        assertTrue(vm.sesionVencida)
        assertTrue(vm.anuncios.isEmpty())
    }

    @Test
    fun limpiarError() {
        vm.eliminar(token, 1L, false)

        assertNotNull(vm.error)

        vm.limpiarError()

        assertNull(vm.error)
    }

    @Test
    fun limpiarMensaje() = runTest(dispatcher) {
        val nuevo = anuncio.copy(id = null)

        coEvery {
            api.crear(bearer, nuevo)
        } returns anuncio

        vm.guardar(token, nuevo, true)
        advanceUntilIdle()

        vm.limpiarMensaje()

        assertNull(vm.mensaje)
    }
}