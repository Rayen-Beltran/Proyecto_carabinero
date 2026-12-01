
package com.example.proyectocarabinero

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.proyectocarabinero.data.AppDb
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    instrumentedPackages = [
        "com.example.proyectocarabinero"
    ]
)
class AppDbTest {

    private lateinit var app: Application
    private lateinit var db: AppDb

    @Before
    fun preparar() {
        app = ApplicationProvider.getApplicationContext()
        app.deleteDatabase("carabinero.db")
        db = AppDb(app)
    }

    @After
    fun limpiar() {
        db.close()
        app.deleteDatabase("carabinero.db")
    }

    private fun crearUsuario(): Long {
        assertTrue(
            db.register("Juan", "juan@test.cl", "123456")
        )

        return db.login("juan@test.cl", "123456")!!.id
    }

    @Test
    fun registrarUsuarioCorrectamente() {
        assertTrue(
            db.register("Juan", "juan@test.cl", "123456")
        )
    }

    @Test
    fun impedirCorreoDuplicado() {
        crearUsuario()

        assertFalse(
            db.register("Pedro", "juan@test.cl", "abcdef")
        )
    }

    @Test
    fun loginCorrecto() {
        crearUsuario()

        val user = db.login("juan@test.cl", "123456")

        assertNotNull(user)
        assertEquals("Juan", user!!.name)
        assertEquals("juan@test.cl", user.email)
    }

    @Test
    fun loginConContrasenaIncorrecta() {
        crearUsuario()

        assertNull(
            db.login("juan@test.cl", "incorrecta")
        )
    }

    @Test
    fun loginUsuarioInexistente() {
        assertNull(
            db.login("nadie@test.cl", "123456")
        )
    }

    @Test
    fun correoNoDistingueMayusculas() {
        crearUsuario()

        assertNotNull(
            db.login("JUAN@TEST.CL", "123456")
        )
    }

    @Test
    fun obtenerUsuarioPorId() {
        val id = crearUsuario()

        val user = db.getUser(id)

        assertNotNull(user)
        assertEquals(id, user!!.id)
        assertEquals("Juan", user.name)
    }

    @Test
    fun obtenerUsuarioInexistente() {
        assertNull(db.getUser(999L))
    }

    @Test
    fun comprobarContrasenaCorrecta() {
        val id = crearUsuario()

        assertTrue(db.checkPassword(id, "123456"))
    }

    @Test
    fun comprobarContrasenaIncorrecta() {
        val id = crearUsuario()

        assertFalse(db.checkPassword(id, "incorrecta"))
    }

    @Test
    fun comprobarContrasenaUsuarioInexistente() {
        assertFalse(db.checkPassword(999L, "123456"))
    }

    @Test
    fun actualizarUsuarioSinCambiarContrasena() {
        val id = crearUsuario()

        assertTrue(
            db.updateUser(id, "Pedro", "pedro@test.cl", "")
        )

        val user = db.getUser(id)!!

        assertEquals("Pedro", user.name)
        assertEquals("pedro@test.cl", user.email)
        assertTrue(db.checkPassword(id, "123456"))
    }

    @Test
    fun actualizarContrasena() {
        val id = crearUsuario()

        assertTrue(
            db.updateUser(
                id,
                "Juan",
                "juan@test.cl",
                "nueva123"
            )
        )

        assertFalse(db.checkPassword(id, "123456"))
        assertTrue(db.checkPassword(id, "nueva123"))
    }

    @Test
    fun actualizarCorreoDuplicado() {
        val id = crearUsuario()

        db.register("Pedro", "pedro@test.cl", "123456")

        assertFalse(
            db.updateUser(id, "Juan", "pedro@test.cl", "")
        )
    }

    @Test
    fun actualizarUsuarioInexistente() {
        assertFalse(
            db.updateUser(999L, "Juan", "juan@test.cl", "")
        )
    }

    @Test
    fun contrasenaNoSeAlmacenaEnTextoPlano() {
        val id = crearUsuario()

        db.readableDatabase.rawQuery(
            "SELECT salt, hash FROM users WHERE id=?",
            arrayOf(id.toString())
        ).use { cursor ->

            assertTrue(cursor.moveToFirst())

            val salt = cursor.getString(0)
            val hash = cursor.getString(1)

            assertTrue(salt.isNotEmpty())
            assertNotEquals("123456", hash)
            assertEquals(64, hash.length)
        }
    }

    @Test
    fun usuariosConMismaContrasenaTienenHashDistinto() {
        crearUsuario()
        db.register("Pedro", "pedro@test.cl", "123456")

        db.readableDatabase.rawQuery(
            "SELECT hash FROM users ORDER BY id",
            null
        ).use { cursor ->

            assertTrue(cursor.moveToFirst())
            val primero = cursor.getString(0)

            assertTrue(cursor.moveToNext())
            val segundo = cursor.getString(0)

            assertNotEquals(primero, segundo)
        }
    }

    @Test
    fun agregarDocumento() {
        val id = crearUsuario()

        db.addDoc(
            id,
            "archivo.pdf",
            "content://documento/1",
            "application/pdf",
            1024L
        )

        val documentos = db.docs(id)

        assertEquals(1, documentos.size)
        assertEquals("archivo.pdf", documentos.first().name)
        assertEquals(1024L, documentos.first().size)
        assertEquals("application/pdf", documentos.first().mime)
        assertEquals(
            "content://documento/1",
            documentos.first().uri
        )
        assertTrue(documentos.first().createdAt > 0)
    }

    @Test
    fun usuarioSinDocumentos() {
        val id = crearUsuario()

        assertTrue(db.docs(id).isEmpty())
    }

    @Test
    fun documentosSeparadosPorUsuario() {
        val id1 = crearUsuario()

        db.register("Pedro", "pedro@test.cl", "123456")

        val id2 = db.login(
            "pedro@test.cl",
            "123456"
        )!!.id

        db.addDoc(
            id1,
            "archivo.pdf",
            "content://documento/1",
            "application/pdf",
            100L
        )

        assertEquals(1, db.docs(id1).size)
        assertTrue(db.docs(id2).isEmpty())
    }

    @Test
    fun eliminarDocumento() {
        val id = crearUsuario()

        db.addDoc(
            id,
            "archivo.pdf",
            "content://documento/1",
            "application/pdf",
            100L
        )

        val documento = db.docs(id).first()

        db.deleteDoc(documento.id)

        assertTrue(db.docs(id).isEmpty())
    }

    @Test
    fun actualizarEstructuraBaseDeDatos() {
        crearUsuario()

        db.onUpgrade(db.writableDatabase, 1, 2)

        assertNull(
            db.login("juan@test.cl", "123456")
        )

        assertTrue(
            db.register("Nuevo", "nuevo@test.cl", "123456")
        )
    }
}
