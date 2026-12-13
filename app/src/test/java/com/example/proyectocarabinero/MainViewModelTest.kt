package com.example.proyectocarabinero

import android.app.Application
import android.net.Uri

import androidx.test.core.app.ApplicationProvider

import com.example.proyectocarabinero.data.RolUsuario
import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.MainViewModel

import io.mockk.*

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*

import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var app: Application
    private lateinit var vm: MainViewModel
    private lateinit var api: UsuariosApi

    private val respuesta = LoginResponse(
        token = "token-prueba",
        id = 11L,
        nombre = "Juan",
        apellido = "Perez",
        correo = "juan@alumno.cl",
        rol = "ALUMNO",
        cambiarPassword = false
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)

        app = ApplicationProvider.getApplicationContext()

        app.deleteDatabase("carabinero.db")

        File(app.filesDir, "avatars").deleteRecursively()

        api = mockk()

        mockkObject(UsuariosNet)

        every {
            UsuariosNet.usuarios
        } returns api

        coEvery {
            api.login(any())
        } returns respuesta

        vm = MainViewModel(app)
    }

    @After
    fun limpiar() {
        vm.logout()
        vm.closeDb()

        app.deleteDatabase("carabinero.db")

        File(app.filesDir, "avatars").deleteRecursively()

        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun estadoInicial() {
        assertNull(vm.user)
        assertNull(vm.rol)
        assertNull(vm.tokenActual())
        assertTrue(vm.documents.isEmpty())
    }

    @Test
    fun iniciarSesionAlumno() = runTest(dispatcher) {
        vm.iniciarSesion("juan@alumno.cl", "password-prueba")

        advanceUntilIdle()

        assertEquals(11L, vm.user?.id)
        assertEquals("Juan Perez", vm.user?.name)
        assertEquals(RolUsuario.ALUMNO, vm.rol)
        assertEquals("token-prueba", vm.tokenActual())
    }

    @Test
    fun iniciarSesionProfesor() = runTest(dispatcher) {
        coEvery {
            api.login(any())
        } returns respuesta.copy(rol = "PROFESOR")

        vm.iniciarSesion("profesor@test.cl", "password-prueba")

        advanceUntilIdle()

        assertTrue(vm.puedeGestionarAnuncios())
        assertTrue(vm.puedeGestionarCuestionarios())
        assertFalse(vm.puedeResolverCuestionarios())
        assertFalse(vm.puedeGestionarUsuarios())
    }

    @Test
    fun iniciarSesionAdministrador() = runTest(dispatcher) {
        coEvery {
            api.login(any())
        } returns respuesta.copy(rol = "ADMINISTRADOR")

        vm.iniciarSesion("admin@test.cl", "password-prueba")

        advanceUntilIdle()

        assertTrue(vm.puedeGestionarUsuarios())
        assertTrue(vm.puedeGestionarAnuncios())
        assertFalse(vm.puedeResolverCuestionarios())
        assertFalse(vm.puedeGestionarCuestionarios())
    }

    @Test
    fun permisosAlumno() = runTest(dispatcher) {
        vm.iniciarSesion("juan@alumno.cl", "password-prueba")

        advanceUntilIdle()

        assertTrue(vm.puedeResolverCuestionarios())
        assertFalse(vm.puedeGestionarCuestionarios())
        assertFalse(vm.puedeGestionarAnuncios())
        assertFalse(vm.puedeGestionarUsuarios())
    }

    @Test
    fun cambioObligatorioDePassword() = runTest(dispatcher) {
        coEvery {
            api.login(any())
        } returns respuesta.copy(cambiarPassword = true)

        vm.iniciarSesion("juan@alumno.cl", "temporal")

        advanceUntilIdle()

        assertTrue(vm.requiereCambioPassword)
        assertFalse(vm.puedeResolverCuestionarios())
        assertFalse(vm.puedeGestionarAnuncios())
    }

    @Test
    fun cambiarPasswordInicial() = runTest(dispatcher) {
        coEvery {
            api.login(any())
        } returns respuesta.copy(cambiarPassword = true)

        coEvery {
            api.cambiarPassword(any(), any())
        } returns respuesta.copy(token = "nuevo-token")

        vm.iniciarSesion("juan@alumno.cl", "temporal")
        advanceUntilIdle()

        vm.cambiarPasswordInicial(
            "temporal",
            "nueva-password-prueba"
        )

        advanceUntilIdle()

        assertFalse(vm.requiereCambioPassword)
        assertEquals("nuevo-token", vm.tokenActual())
        assertTrue(vm.puedeResolverCuestionarios())
    }

    @Test
    fun errorDeLogin() = runTest(dispatcher) {
        coEvery {
            api.login(any())
        } throws IOException()

        vm.iniciarSesion("juan@alumno.cl", "incorrecta")

        advanceUntilIdle()

        assertNull(vm.user)
        assertNotNull(vm.errorAuth)
        assertFalse(vm.cargandoAuth)
    }

    @Test
    fun cerrarSesion() = runTest(dispatcher) {
        vm.iniciarSesion("juan@alumno.cl", "password-prueba")
        advanceUntilIdle()

        vm.logout()

        assertNull(vm.user)
        assertNull(vm.rol)
        assertNull(vm.tokenActual())
        assertTrue(vm.documents.isEmpty())
    }

    @Test
    fun mostrarMensaje() {
        vm.showMessage("Prueba")

        assertEquals("Prueba", vm.message)
    }

    @Test
    fun consumirMensaje() {
        vm.showMessage("Prueba")
        vm.consumeMessage()

        assertNull(vm.message)
    }

    @Test
    fun agregarDocumentoSinSesion() {
        vm.addDocument(Uri.parse("content://archivo/1"))

        assertTrue(vm.documents.isEmpty())
    }

    @Test
    fun formatosPermitidos() {
        assertTrue(
            MainViewModel.ALLOWED_MIME.contains("application/pdf")
        )

        assertFalse(
            MainViewModel.ALLOWED_MIME.contains("image/png")
        )
    }

    @Test
    fun usuarioSinFoto() {
        assertFalse(vm.hasPhoto())
        assertNull(vm.loadPhoto())
    }

    @Test
    fun guardarFotoCapturada() = runTest(dispatcher) {
        vm.iniciarSesion("juan@alumno.cl", "password-prueba")
        advanceUntilIdle()

        val carpeta = File(app.filesDir, "avatars")
        carpeta.mkdirs()

        File(carpeta, "tmp.jpg").writeBytes(
            byteArrayOf(1, 2, 3)
        )

        vm.onPhotoTaken(true)

        assertTrue(vm.hasPhoto())
        assertFalse(File(carpeta, "tmp.jpg").exists())
    }

    @Test
    fun eliminarFoto() = runTest(dispatcher) {
        vm.iniciarSesion("juan@alumno.cl", "password-prueba")
        advanceUntilIdle()

        val carpeta = File(app.filesDir, "avatars")
        carpeta.mkdirs()

        File(carpeta, "remote_11.jpg").writeBytes(
            byteArrayOf(1, 2, 3)
        )

        vm.removePhoto()

        assertFalse(vm.hasPhoto())
    }
}