package com.example.proyectocarabinero

import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.MateriasViewModel

import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*

import org.junit.*
import org.junit.Assert.*

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.HttpException
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MateriasViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var api: MateriasApi
    private lateinit var vm: MateriasViewModel

    private val token = "prueba"
    private val bearer = "Bearer prueba"

    private val anuncio = AnuncioMateriaRemoto(
        1L,
        1,
        16L,
        "Rodrigo",
        "Evaluación",
        "Estudiar unidad 1",
        "2026-12-13"
    )

    private val documento = DocumentoMateriaRemoto(
        1L,
        1,
        16L,
        "Rodrigo",
        "unidad.pdf",
        1024L,
        "2026-12-13"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)

        api = mockk()
        vm = MateriasViewModel(api)

        coEvery {
            api.listarAnuncios(bearer, 1)
        } returns listOf(anuncio)

        coEvery {
            api.listarDocumentos(bearer, 1)
        } returns listOf(documento)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun estadoInicial() {
        assertTrue(vm.anuncios.isEmpty())
        assertTrue(vm.documentos.isEmpty())
        assertFalse(vm.cargando)
        assertNull(vm.error)
        assertNull(vm.mensaje)
        assertNull(vm.archivoAbierto)
        assertFalse(vm.anuncioGuardado)
    }

    @Test
    fun cargarMateria() = runTest(dispatcher) {
        vm.cargar(token, 1)
        advanceUntilIdle()

        assertEquals(listOf(anuncio), vm.anuncios)
        assertEquals(listOf(documento), vm.documentos)
        assertFalse(vm.cargando)
    }

    @Test
    fun crearAnuncio() = runTest(dispatcher) {
        coEvery {
            api.crearAnuncio(
                bearer,
                1,
                AnuncioMateriaRequest(
                    "Evaluación",
                    "Estudiar unidad 1"
                )
            )
        } returns ContenidoCreado(1L)

        vm.guardarAnuncio(
            token, 1, null,
            " Evaluación ",
            " Estudiar unidad 1 ",
            true
        )

        advanceUntilIdle()

        assertTrue(vm.anuncioGuardado)
        assertNotNull(vm.mensaje)
        assertEquals(1, vm.anuncios.size)

        vm.limpiarAnuncioGuardado()
        vm.limpiarMensaje()

        assertFalse(vm.anuncioGuardado)
        assertNull(vm.mensaje)
    }

    @Test
    fun editarAnuncio() = runTest(dispatcher) {
        val actualizado = anuncio.copy(
            titulo = "Nuevo titulo"
        )

        coEvery {
            api.editarAnuncio(
                bearer,
                1,
                1L,
                AnuncioMateriaRequest(
                    "Nuevo titulo",
                    "Contenido"
                )
            )
        } returns Response.success<Unit>(204, null)

        coEvery {
            api.listarAnuncios(bearer, 1)
        } returns listOf(actualizado)

        vm.guardarAnuncio(
            token, 1, 1L,
            "Nuevo titulo",
            "Contenido",
            true
        )

        advanceUntilIdle()

        assertEquals(
            "Nuevo titulo",
            vm.anuncios.first().titulo
        )

        assertTrue(vm.anuncioGuardado)
    }

    @Test
    fun eliminarAnuncio() = runTest(dispatcher) {
        vm.cargar(token, 1)
        advanceUntilIdle()

        coEvery {
            api.eliminarAnuncio(bearer, 1, 1L)
        } returns Response.success<Unit>(204, null)

        vm.eliminarAnuncio(token, 1, 1L, true)
        advanceUntilIdle()

        assertTrue(vm.anuncios.isEmpty())
        assertNotNull(vm.mensaje)
    }

    @Test
    fun eliminarDocumento() = runTest(dispatcher) {
        vm.cargar(token, 1)
        advanceUntilIdle()

        coEvery {
            api.eliminarDocumento(bearer, 1, 1L)
        } returns Response.success<Unit>(204, null)

        vm.eliminarDocumento(token, 1, 1L, true)
        advanceUntilIdle()

        assertTrue(vm.documentos.isEmpty())
        assertNotNull(vm.mensaje)
    }

    @Test
    fun anuncioInvalido() = runTest(dispatcher) {
        vm.guardarAnuncio(
            token, 1, null, "", "", true
        )

        advanceUntilIdle()

        assertNotNull(vm.error)

        coVerify(exactly = 0) {
            api.crearAnuncio(any(), any(), any())
        }
    }

    @Test
    fun usuarioSinPermisos() = runTest(dispatcher) {
        vm.guardarAnuncio(
            token, 1, null, "Titulo", "Contenido", false
        )

        assertNotNull(vm.error)

        vm.eliminarAnuncio(token, 1, 1L, false)
        assertNotNull(vm.error)

        vm.eliminarDocumento(token, 1, 1L, false)
        assertNotNull(vm.error)

        advanceUntilIdle()

        coVerify(exactly = 0) {
            api.crearAnuncio(any(), any(), any())
            api.eliminarAnuncio(any(), any(), any())
            api.eliminarDocumento(any(), any(), any())
        }

        vm.limpiarError()
        assertNull(vm.error)
    }

    @Test
    fun erroresHttp() = runTest(dispatcher) {
        listOf(400, 403, 404, 413, 429, 503, 500, 401)
            .forEach { codigo ->

                coEvery {
                    api.listarAnuncios(bearer, 1)
                } throws HttpException(
                    Response.error<Unit>(
                        codigo,
                        ResponseBody.create(null, "")
                    )
                )

                vm.cargar(token, 1)
                advanceUntilIdle()

                assertNotNull(vm.error)
                assertFalse(vm.cargando)
            }

        assertTrue(vm.sesionVencida)
        assertTrue(vm.documentos.isEmpty())
        assertTrue(vm.anuncios.isEmpty())
    }

    @Test
    fun errorConexion() = runTest(dispatcher) {
        coEvery {
            api.listarAnuncios(bearer, 1)
        } throws IOException()

        vm.cargar(token, 1)
        advanceUntilIdle()

        assertNotNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun errorValidacion() = runTest(dispatcher) {
        coEvery {
            api.listarAnuncios(bearer, 1)
        } throws IllegalArgumentException("Datos inválidos")

        vm.cargar(token, 1)
        advanceUntilIdle()

        assertEquals("Datos inválidos", vm.error)
    }

    @Test
    fun errorInesperado() = runTest(dispatcher) {
        coEvery {
            api.listarAnuncios(bearer, 1)
        } throws IllegalStateException()

        vm.cargar(token, 1)
        advanceUntilIdle()

        assertNotNull(vm.error)
    }

    @Test
    fun errorAlEliminarDocumento() = runTest(dispatcher) {
        vm.cargar(token, 1)
        advanceUntilIdle()

        coEvery {
            api.eliminarDocumento(bearer, 1, 1L)
        } returns Response.error<Unit>(
            404,
            ResponseBody.create(null, "")
        )

        vm.eliminarDocumento(token, 1, 1L, true)
        advanceUntilIdle()

        assertNotNull(vm.error)
        assertEquals(1, vm.documentos.size)
    }

    @Test
    fun consumirArchivo() {
        vm.consumirArchivo()
        assertNull(vm.archivoAbierto)
    }

    @Test
    fun evitarSolicitudesSimultaneas() = runTest(dispatcher) {
        vm.cargar(token, 1)
        vm.cargar(token, 1)

        advanceUntilIdle()

        coVerify(exactly = 1) {
            api.listarAnuncios(bearer, 1)
        }
    }
}