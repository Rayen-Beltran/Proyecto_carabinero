package com.example.proyectocarabinero

import com.example.proyectocarabinero.data.*
import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.AdminUsuariosViewModel

import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*

import org.junit.*
import org.junit.Assert.*

import okhttp3.ResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AdminUsuariosViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var api: AdminUsuariosApi
    private lateinit var repository: AdminUsuariosRepository
    private lateinit var vm: AdminUsuariosViewModel

    private val token = "prueba"
    private val bearer = "Bearer prueba"

    private val alumno = UsuarioAdmin(
        11L,
        "Juan",
        "Perez",
        "juan@alumno.cl",
        "ALUMNO",
        true,
        false
    )

    private val profesor = UsuarioAdmin(
        16L,
        "Rodrigo",
        "Salinas",
        "rodrigo@profe.cl",
        "PROFESOR",
        true,
        false
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)

        api = mockk()
        repository = AdminUsuariosRepository(api)
        vm = AdminUsuariosViewModel(repository)

        coEvery {
            api.listar(bearer)
        } returns listOf(alumno, profesor)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun estadoInicial() {
        assertTrue(vm.usuarios.isEmpty())
        assertNull(vm.error)
        assertNull(vm.mensaje)
        assertNull(vm.credenciales)
        assertFalse(vm.cargando)
        assertFalse(vm.sesionVencida)
    }

    @Test
    fun listarUsuarios() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        assertEquals(2, vm.usuarios.size)
        assertFalse(vm.cargando)
    }

    @Test
    fun buscarUsuario() = runTest(dispatcher) {
        coEvery {
            api.buscar(bearer, 11L)
        } returns alumno

        assertEquals(
            alumno,
            repository.buscar(token, 11L)
        )
    }

    @Test
    fun filtrarUsuarios() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        assertEquals(
            listOf(alumno),
            vm.filtrar(RolUsuario.ALUMNO, "")
        )

        assertEquals(
            listOf(profesor),
            vm.filtrar(RolUsuario.PROFESOR, "")
        )

        listOf("JUAN", "Perez", "@alumno.cl", "  Juan  ")
            .forEach {
                assertEquals(
                    listOf(alumno),
                    vm.filtrar(RolUsuario.ALUMNO, it)
                )
            }

        assertTrue(
            vm.filtrar(RolUsuario.ALUMNO, "Inexistente").isEmpty()
        )

        assertTrue(
            vm.filtrar(RolUsuario.ADMINISTRADOR, "").isEmpty()
        )
    }

    @Test
    fun crearUsuario() = runTest(dispatcher) {
        val resultado = UsuarioCreadoResponse(
            alumno, "temporal-prueba"
        )

        coEvery {
            api.crear(
                bearer,
                CrearUsuarioRequest("Juan", "Perez", "ALUMNO")
            )
        } returns resultado

        vm.crear(
            token,
            " Juan ",
            " Perez ",
            RolUsuario.ALUMNO
        )

        advanceUntilIdle()

        assertEquals(alumno, vm.usuarios.first())
        assertEquals(resultado, vm.credenciales)
        assertNotNull(vm.mensaje)

        vm.limpiarCredenciales()
        vm.limpiarMensaje()

        assertNull(vm.credenciales)
        assertNull(vm.mensaje)
    }

    @Test
    fun editarUsuario() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        val editado = alumno.copy(nombre = "Pedro")

        coEvery {
            api.editar(
                bearer, 11L,
                EditarUsuarioRequest("Pedro", "Perez")
            )
        } returns editado

        vm.editar(token, 11L, " Pedro ", " Perez ")
        advanceUntilIdle()

        assertEquals(
            "Pedro",
            vm.usuarios.first { it.id == 11L }.nombre
        )

        assertEquals(2, vm.usuarios.size)
    }

    @Test
    fun desactivarUsuario() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        coEvery {
            api.cambiarEstado(
                bearer, 11L, EstadoUsuarioRequest(false)
            )
        } returns alumno.copy(activo = false)

        vm.cambiarEstado(token, 11L, false)
        advanceUntilIdle()

        assertFalse(vm.usuarios.first().activo)
        assertEquals("Cuenta desactivada", vm.mensaje)
    }

    @Test
    fun activarUsuario() = runTest(dispatcher) {
        coEvery {
            api.cambiarEstado(
                bearer, 11L, EstadoUsuarioRequest(true)
            )
        } returns alumno

        vm.cambiarEstado(token, 11L, true)
        advanceUntilIdle()

        assertTrue(vm.usuarios.first().activo)
        assertEquals("Cuenta activada", vm.mensaje)
    }

    @Test
    fun restablecerPassword() = runTest(dispatcher) {
        vm.cargar(token)
        advanceUntilIdle()

        val resultado = UsuarioCreadoResponse(
            alumno.copy(cambiarPassword = true),
            "nueva-temporal"
        )

        coEvery {
            api.restablecerPassword(bearer, 11L)
        } returns resultado

        vm.restablecerPassword(token, 11L)
        advanceUntilIdle()

        assertTrue(vm.usuarios.first().cambiarPassword)
        assertEquals(resultado, vm.credenciales)
    }

    @Test
    fun erroresHttp() = runTest(dispatcher) {
        listOf(400, 403, 404, 409, 429, 500, 401)
            .forEach { codigo ->

                coEvery {
                    api.listar(bearer)
                } throws HttpException(
                    Response.error<Unit>(
                        codigo,
                        ResponseBody.create(null, "")
                    )
                )

                vm.cargar(token)
                advanceUntilIdle()

                assertNotNull(vm.error)
                assertFalse(vm.cargando)

                vm.limpiarError()
                assertNull(vm.error)
            }

        assertTrue(vm.sesionVencida)
    }

    @Test
    fun errorConexion() = runTest(dispatcher) {
        coEvery {
            api.listar(bearer)
        } throws IOException()

        vm.cargar(token)
        advanceUntilIdle()

        assertEquals(
            "No se pudo conectar con el servidor",
            vm.error
        )
    }

    @Test
    fun errorInesperado() = runTest(dispatcher) {
        coEvery {
            api.listar(bearer)
        } throws IllegalStateException()

        vm.cargar(token)
        advanceUntilIdle()

        assertNotNull(vm.error)
    }

    @Test
    fun evitarSolicitudesSimultaneas() = runTest(dispatcher) {
        vm.cargar(token)
        vm.cargar(token)

        advanceUntilIdle()

        coVerify(exactly = 1) {
            api.listar(bearer)
        }
    }
}