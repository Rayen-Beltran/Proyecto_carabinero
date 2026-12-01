package com.example.proyectocarabinero

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.proyectocarabinero.data.AppDb
import com.example.proyectocarabinero.viewmodel.MainViewModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainViewModelTest {

    private lateinit var app: Application
    private lateinit var vm: MainViewModel

    @Before
    fun preparar() {
        app = ApplicationProvider.getApplicationContext()

        app.deleteDatabase("carabinero.db")

        app.getSharedPreferences(
            "session",
            Context.MODE_PRIVATE
        ).edit().clear().commit()

        File(app.filesDir, "avatars").deleteRecursively()

        vm = MainViewModel(app)
    }

    @After
    fun limpiar() {
        vm.logout()
        vm.closeDb()

        app.getSharedPreferences(
            "session",
            Context.MODE_PRIVATE
        ).edit().clear().commit()

        File(app.filesDir, "avatars").deleteRecursively()
        app.deleteDatabase("carabinero.db")
    }

    private fun iniciarSesion() {
        assertTrue(
            vm.register("Juan", "juan@test.cl", "123456")
        )

        assertTrue(
            vm.login("juan@test.cl", "123456")
        )
    }

    @Test
    fun estadoInicialSinSesion() {
        assertNull(vm.user)
        assertTrue(vm.documents.isEmpty())
        assertNull(vm.message)
    }

    @Test
    fun mostrarMensaje() {
        vm.showMessage("Mensaje de prueba")

        assertEquals("Mensaje de prueba", vm.message)
    }

    @Test
    fun consumirMensaje() {
        vm.showMessage("Mensaje")
        vm.consumeMessage()

        assertNull(vm.message)
    }

    @Test
    fun registrarUsuario() {
        assertTrue(
            vm.register("Juan", "juan@test.cl", "123456")
        )

        assertEquals(
            "Cuenta creada. Ahora inicia sesión",
            vm.message
        )
    }

    @Test
    fun registrarCorreoDuplicado() {
        vm.register("Juan", "juan@test.cl", "123456")

        assertFalse(
            vm.register("Pedro", "juan@test.cl", "123456")
        )
    }

    @Test
    fun registroEliminaEspacios() {
        vm.register(
            "  Juan  ",
            "  juan@test.cl  ",
            "123456"
        )

        assertTrue(
            vm.login("juan@test.cl", "123456")
        )

        assertEquals("Juan", vm.user!!.name)
    }

    @Test
    fun inicioSesionCorrecto() {
        iniciarSesion()

        assertNotNull(vm.user)
        assertEquals("Juan", vm.user!!.name)
        assertEquals("juan@test.cl", vm.user!!.email)
    }

    @Test
    fun inicioSesionIncorrecto() {
        vm.register("Juan", "juan@test.cl", "123456")

        assertFalse(
            vm.login("juan@test.cl", "incorrecta")
        )

        assertNull(vm.user)
    }

    @Test
    fun inicioSesionUsuarioInexistente() {
        assertFalse(
            vm.login("nadie@test.cl", "123456")
        )
    }

    @Test
    fun inicioSesionEliminaEspacios() {
        vm.register("Juan", "juan@test.cl", "123456")

        assertTrue(
            vm.login("  juan@test.cl  ", "123456")
        )
    }

    @Test
    fun recuperarSesionGuardada() {
        iniciarSesion()

        val nuevoVm = MainViewModel(app)

        assertNotNull(nuevoVm.user)
        assertEquals(vm.user!!.id, nuevoVm.user!!.id)

        nuevoVm.closeDb()
    }

    @Test
    fun cerrarSesion() {
        iniciarSesion()

        vm.logout()

        assertNull(vm.user)
        assertTrue(vm.documents.isEmpty())

        val nuevoVm = MainViewModel(app)

        assertNull(nuevoVm.user)

        nuevoVm.closeDb()
    }

    @Test
    fun actualizarPerfilSinSesion() {
        val resultado = vm.updateProfile(
            "Pedro",
            "pedro@test.cl",
            "123456",
            ""
        )

        assertEquals("Sesión no válida", resultado)
    }

    @Test
    fun actualizarPerfilConContrasenaIncorrecta() {
        iniciarSesion()

        val resultado = vm.updateProfile(
            "Pedro",
            "pedro@test.cl",
            "incorrecta",
            ""
        )

        assertEquals(
            "La contraseña actual es incorrecta",
            resultado
        )
    }

    @Test
    fun actualizarPerfilCorrectamente() {
        iniciarSesion()

        val resultado = vm.updateProfile(
            "Pedro",
            "pedro@test.cl",
            "123456",
            ""
        )

        assertNull(resultado)
        assertEquals("Pedro", vm.user!!.name)
        assertEquals("pedro@test.cl", vm.user!!.email)
        assertEquals("Datos actualizados", vm.message)
    }

    @Test
    fun actualizarPerfilConCorreoDuplicado() {
        iniciarSesion()

        vm.register("Pedro", "pedro@test.cl", "123456")

        val resultado = vm.updateProfile(
            "Juan",
            "pedro@test.cl",
            "123456",
            ""
        )

        assertEquals(
            "Ese correo ya está registrado",
            resultado
        )
    }

    @Test
    fun cambiarContrasenaDelPerfil() {
        iniciarSesion()

        assertNull(
            vm.updateProfile(
                "Juan",
                "juan@test.cl",
                "123456",
                "nueva123"
            )
        )

        vm.logout()

        assertFalse(
            vm.login("juan@test.cl", "123456")
        )

        assertTrue(
            vm.login("juan@test.cl", "nueva123")
        )
    }

    @Test
    fun formatosPermitidos() {
        assertEquals(3, MainViewModel.ALLOWED_MIME.size)

        assertTrue(
            MainViewModel.ALLOWED_MIME.contains(
                "application/pdf"
            )
        )

        assertTrue(
            MainViewModel.ALLOWED_MIME.contains(
                "application/msword"
            )
        )

        assertTrue(
            MainViewModel.ALLOWED_MIME.contains(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            )
        )

        assertFalse(
            MainViewModel.ALLOWED_MIME.contains("image/png")
        )
    }

    @Test
    fun agregarDocumentoSinSesion() {
        vm.addDocument(Uri.parse("content://archivo/1"))

        assertTrue(vm.documents.isEmpty())
    }

    @Test
    fun rechazarDocumentoSinFormatoValido() {
        iniciarSesion()

        vm.addDocument(Uri.parse("content://archivo/1"))

        assertEquals(
            "Solo se permiten archivos PDF o Word (.doc, .docx)",
            vm.message
        )

        assertTrue(vm.documents.isEmpty())
    }

    @Test
    fun cargarDocumentosAlIniciarSesion() {
        iniciarSesion()

        val id = vm.user!!.id

        val db = AppDb(app)

        db.addDoc(
            id,
            "archivo.pdf",
            "content://archivo/1",
            "application/pdf",
            1024L
        )

        db.close()

        vm.logout()
        vm.login("juan@test.cl", "123456")

        assertEquals(1, vm.documents.size)
        assertEquals("archivo.pdf", vm.documents.first().name)
    }

    @Test
    fun eliminarDocumento() {
        iniciarSesion()

        val db = AppDb(app)

        db.addDoc(
            vm.user!!.id,
            "archivo.pdf",
            "content://archivo/1",
            "application/pdf",
            1024L
        )

        db.close()

        vm.logout()
        vm.login("juan@test.cl", "123456")

        vm.deleteDocument(vm.documents.first())

        assertTrue(vm.documents.isEmpty())
        assertEquals("Documento eliminado", vm.message)
    }

    @Test
    fun usuarioSinFoto() {
        iniciarSesion()

        assertFalse(vm.hasPhoto())
        assertNull(vm.loadPhoto())
    }

    @Test
    fun cancelarCapturaDeFoto() {
        iniciarSesion()

        val version = vm.photoVersion

        vm.onPhotoTaken(false)

        assertEquals(version, vm.photoVersion)
        assertFalse(vm.hasPhoto())
    }

    @Test
    fun guardarFotoCapturada() {
        iniciarSesion()

        val carpeta = File(app.filesDir, "avatars")
        carpeta.mkdirs()

        File(carpeta, "tmp.jpg").writeBytes(
            byteArrayOf(1, 2, 3)
        )

        val version = vm.photoVersion

        vm.onPhotoTaken(true)

        assertTrue(vm.hasPhoto())
        assertEquals(version + 1, vm.photoVersion)

        assertEquals(
            "Foto de perfil actualizada",
            vm.message
        )

        assertFalse(File(carpeta, "tmp.jpg").exists())
    }

    @Test
    fun eliminarFotoDePerfil() {
        iniciarSesion()

        val carpeta = File(app.filesDir, "avatars")
        carpeta.mkdirs()

        File(
            carpeta,
            "${vm.user!!.id}.jpg"
        ).writeBytes(byteArrayOf(1, 2, 3))

        assertTrue(vm.hasPhoto())

        val version = vm.photoVersion

        vm.removePhoto()

        assertFalse(vm.hasPhoto())
        assertEquals(version + 1, vm.photoVersion)
        assertEquals("Foto eliminada", vm.message)
    }

    @Test
    fun errorAlCargarFotoDesdeGaleria() {
        iniciarSesion()

        vm.setPhotoFromGallery(
            Uri.parse("content://imagen/inexistente")
        )

        assertEquals(
            "No se pudo cargar la imagen",
            vm.message
        )
    }
}