package com.example.proyectocarabinero

import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.CuestionariosViewModel
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.HttpException
import org.junit.*
import org.junit.Assert.*
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CuestionariosViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var api: CuestionariosApi
    private lateinit var vm: CuestionariosViewModel

    private val token = "prueba"
    private val bearer = "Bearer prueba"

    private val resumen = ResumenCuestionario(
        1L, 1, 16L, "Evaluación", 1, 10
    )

    private val pregunta = PreguntaRemota(
        1L, "Cuanto es 2+2?", listOf("3", "4", "5"), 10
    )

    private val detalle = DetalleCuestionario(
        1L, "Evaluación", listOf(pregunta), 10
    )

    private val request = CrearCuestionarioRequest(
        1,
        "Evaluación",
        listOf(
            CrearPreguntaRequest(
                "Cuanto es 2+2?",
                listOf("3", "4", "5"),
                1,
                10
            )
        )
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        api = mockk()
        vm = CuestionariosViewModel(api)

        coEvery {
            api.listar(bearer, 1)
        } returns listOf(resumen)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun estadoInicial() {
        assertTrue(vm.cuestionarios.isEmpty())
        assertNull(vm.detalle)
        assertNull(vm.edicion)
        assertNull(vm.resultado)
        assertNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun cargarCuestionarios() = runTest(dispatcher) {
        vm.cargar(token, 1)
        advanceUntilIdle()

        assertEquals(listOf(resumen), vm.cuestionarios)
        assertFalse(vm.cargando)
    }

    @Test
    fun crearCuestionario() = runTest(dispatcher) {
        coEvery {
            api.crear(bearer, request)
        } returns CuestionarioCreado(1L)

        vm.crear(token, request, true)
        advanceUntilIdle()

        assertTrue(vm.publicado)
        assertNotNull(vm.mensaje)
        assertEquals(1, vm.cuestionarios.size)

        vm.limpiarPublicado()
        vm.limpiarMensaje()

        assertFalse(vm.publicado)
        assertNull(vm.mensaje)
    }

    @Test
    fun abrirEdicion() = runTest(dispatcher) {
        coEvery {
            api.obtenerParaEditar(bearer, 1L)
        } returns request

        vm.abrirEdicion(token, 1L, true)
        advanceUntilIdle()

        assertEquals(1L, vm.edicion?.id)
        assertEquals(request, vm.edicion?.datos)

        vm.cerrarEdicion()
        assertNull(vm.edicion)
    }

    @Test
    fun editarCuestionario() = runTest(dispatcher) {
        val editado = request.copy(titulo = "Actualizado")

        coEvery {
            api.editar(bearer, 1L, editado)
        } returns Response.success<Unit>(204, null)

        coEvery {
            api.listar(bearer, 1)
        } returns listOf(
            resumen.copy(titulo = "Actualizado")
        )

        vm.editar(token, 1L, editado, true)
        advanceUntilIdle()

        assertEquals(
            "Actualizado",
            vm.cuestionarios.first().titulo
        )

        assertNull(vm.edicion)
        assertNotNull(vm.mensaje)
    }

    @Test
    fun eliminarCuestionario() = runTest(dispatcher) {
        vm.cargar(token, 1)
        advanceUntilIdle()

        coEvery {
            api.eliminar(bearer, 1L)
        } returns Response.success<Unit>(204, null)

        vm.eliminar(token, 1L, true)
        advanceUntilIdle()

        assertTrue(vm.cuestionarios.isEmpty())
        assertNotNull(vm.mensaje)
    }

    @Test
    fun abrirCuestionario() = runTest(dispatcher) {
        coEvery {
            api.obtener(bearer, 1L)
        } returns detalle

        vm.abrir(token, 1L, true)
        advanceUntilIdle()

        assertEquals(detalle, vm.detalle)

        vm.cerrarCuestionario()
        assertNull(vm.detalle)
    }

    @Test
    fun responderCorrectamente() = runTest(dispatcher) {
        coEvery {
            api.obtener(bearer, 1L)
        } returns detalle

        coEvery {
            api.resolver(bearer, 1L, any())
        } returns ResultadoCuestionario(1L, 10, 10)

        vm.abrir(token, 1L, true)
        advanceUntilIdle()

        vm.resolver(token, mapOf(1L to 1), true)
        advanceUntilIdle()

        assertEquals(10, vm.resultado?.puntajeObtenido)
        assertEquals(10, vm.resultado?.puntajeMaximo)

        coVerify(exactly = 1) {
            api.resolver(
                bearer,
                1L,
                ResolverCuestionarioRequest(
                    listOf(RespuestaCuestionarioRequest(1L, 1))
                )
            )
        }

        vm.resolver(token, mapOf(1L to 1), true)
        advanceUntilIdle()

        coVerify(exactly = 1) {
            api.resolver(any(), any(), any())
        }

        vm.cerrarCuestionario()
        assertNull(vm.resultado)
    }

    @Test
    fun respuestasInvalidas() = runTest(dispatcher) {
        coEvery {
            api.obtener(bearer, 1L)
        } returns detalle

        vm.abrir(token, 1L, true)
        advanceUntilIdle()

        val casos = listOf(
            emptyMap<Long, Int>(),
            mapOf(1L to -1),
            mapOf(1L to 5),
            mapOf(99L to 1)
        )

        casos.forEach {
            vm.resolver(token, it, true)
            advanceUntilIdle()
            assertNotNull(vm.error)
        }

        coVerify(exactly = 0) {
            api.resolver(any(), any(), any())
        }
    }

    @Test
    fun resultadosPersonales() = runTest(dispatcher) {
        val resultado = MiResultado(
            1L, 1L, "Evaluación", 1, 10, 10
        )

        coEvery {
            api.misResultados(bearer)
        } returns listOf(
            resultado,
            resultado.copy(materiaId = 2)
        )

        vm.cargarMisResultados(token, 1, true)
        advanceUntilIdle()

        assertEquals(listOf(resultado), vm.historial)

        vm.cerrarHistorial()
        assertNull(vm.historial)
    }

    @Test
    fun resultadosAlumnos() = runTest(dispatcher) {
        val alumno = ResultadoAlumno(
            1L, 11L, "Juan", "Perez",
            "juan@test.cl", 10, 10
        )

        coEvery {
            api.resultadosAlumnos(bearer, 1L)
        } returns listOf(alumno)

        vm.cargarResultadosAlumnos(token, 1L, true)
        advanceUntilIdle()

        assertEquals(listOf(alumno), vm.resultadosAlumnos)

        vm.cerrarResultadosAlumnos()
        assertNull(vm.resultadosAlumnos)
    }

    @Test
    fun operacionesSinPermisos() = runTest(dispatcher) {
        vm.crear(token, request, false)
        assertNotNull(vm.error)

        vm.abrirEdicion(token, 1L, false)
        assertNotNull(vm.error)

        vm.editar(token, 1L, request, false)
        assertNotNull(vm.error)

        vm.eliminar(token, 1L, false)
        assertNotNull(vm.error)

        vm.abrir(token, 1L, false)
        assertNotNull(vm.error)

        vm.resolver(token, emptyMap(), false)
        assertNotNull(vm.error)

        vm.cargarMisResultados(token, 1, false)
        assertNotNull(vm.error)

        vm.cargarResultadosAlumnos(token, 1L, false)
        assertNotNull(vm.error)

        advanceUntilIdle()

        coVerify(exactly = 0) {
            api.crear(any(), any())
            api.editar(any(), any(), any())
            api.eliminar(any(), any())
            api.obtener(any(), any())
            api.obtenerParaEditar(any(), any())
            api.resolver(any(), any(), any())
            api.misResultados(any())
            api.resultadosAlumnos(any(), any())
        }

        vm.limpiarError()
        assertNull(vm.error)
    }

    @Test
    fun cuestionarioConIntentos() = runTest(dispatcher) {
        coEvery {
            api.eliminar(bearer, 1L)
        } returns Response.error<Unit>(
            409, ResponseBody.create(null, "")
        )

        vm.eliminar(token, 1L, true)
        advanceUntilIdle()

        assertTrue(vm.error!!.contains("respuestas"))
    }

    @Test
    fun erroresHttp() = runTest(dispatcher) {
        listOf(400, 403, 404, 409, 429, 503, 500, 401)
            .forEach { codigo ->

                coEvery {
                    api.listar(bearer, 1)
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
    }

    @Test
    fun errorConexion() = runTest(dispatcher) {
        coEvery {
            api.listar(bearer, 1)
        } throws IOException()

        vm.cargar(token, 1)
        advanceUntilIdle()

        assertNotNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun evitarSolicitudesSimultaneas() = runTest(dispatcher) {
        vm.cargar(token, 1)
        vm.cargar(token, 1)

        advanceUntilIdle()

        coVerify(exactly = 1) {
            api.listar(bearer, 1)
        }
    }
}