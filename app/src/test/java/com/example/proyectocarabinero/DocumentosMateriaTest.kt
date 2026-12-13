package com.example.proyectocarabinero

import android.content.Context
import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns

import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.MateriasViewModel
import com.example.proyectocarabinero.viewmodel.MAX_DOCUMENTO_BYTES

import io.mockk.*

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain

import okhttp3.ResponseBody

import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DocumentosMateriaTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var api: MateriasApi
    private lateinit var vm: MateriasViewModel
    private lateinit var context: Context
    private lateinit var resolver: ContentResolver
    private lateinit var uri: Uri
    private lateinit var cursor: Cursor

    private val token = "prueba"
    private val bearer = "Bearer prueba"

    private val contenido = "Material de estudio".toByteArray()

    private val documento = DocumentoMateriaRemoto(
        1L,
        1,
        16L,
        "Rodrigo",
        "unidad.txt",
        contenido.size.toLong(),
        "2026-12-13"
    )

    @Before
    fun preparar() {

        Dispatchers.setMain(Dispatchers.Unconfined)

        api = mockk()
        context = mockk()
        resolver = mockk()
        uri = mockk()
        cursor = mockk(relaxed = true)

        vm = MateriasViewModel(api)

        every {
            context.applicationContext
        } returns context

        every {
            context.contentResolver
        } returns resolver

        every {
            context.cacheDir
        } returns carpeta.root

        every {
            resolver.query(
                uri,
                any(),
                null,
                null,
                null
            )
        } returns cursor

        every {
            cursor.moveToFirst()
        } returns true

        every {
            cursor.getColumnIndex(
                OpenableColumns.DISPLAY_NAME
            )
        } returns 0

        every {
            cursor.getString(0)
        } returns "unidad.txt"

        every {
            resolver.openInputStream(uri)
        } answers {
            ByteArrayInputStream(contenido)
        }

        coEvery {
            api.listarDocumentos(bearer, 1)
        } returns listOf(documento)

        coEvery {
            api.subirDocumento(bearer, 1, any())
        } returns ContenidoCreado(1L)

        coEvery {
            api.descargarDocumento(bearer, 1, 1L)
        } answers {
            ResponseBody.create(null, contenido)
        }
    }

    @After
    fun limpiar() {

        Dispatchers.resetMain()
        unmockkAll()
    }

    private suspend fun esperarOperacion() {

        withTimeout(10000L) {

            while (vm.cargando) {
                delay(10L)
            }
        }
    }

    @Test
    fun subirDocumentoCorrectamente() = runBlocking {

        vm.subirDocumento(
            context, token, 1, uri, true
        )

        esperarOperacion()

        assertNull(vm.error)
        assertEquals(listOf(documento), vm.documentos)
        assertEquals(
            "Documento publicado correctamente",
            vm.mensaje
        )

        coVerify(exactly = 1) {
            api.subirDocumento(bearer, 1, any())
        }
    }

    @Test
    fun subirDocumentoSinPermisos() = runBlocking {

        vm.subirDocumento(
            context, token, 1, uri, false
        )

        esperarOperacion()

        assertNotNull(vm.error)

        coVerify(exactly = 0) {
            api.subirDocumento(any(), any(), any())
        }
    }

    @Test
    fun rechazarExtensionInvalida() = runBlocking {

        every {
            cursor.getString(0)
        } returns "archivo.exe"

        vm.subirDocumento(
            context, token, 1, uri, true
        )

        esperarOperacion()

        assertEquals(
            "Formato de archivo no permitido",
            vm.error
        )

        coVerify(exactly = 0) {
            api.subirDocumento(any(), any(), any())
        }
    }

    @Test
    fun rechazarDocumentoVacio() = runBlocking {

        every {
            resolver.openInputStream(uri)
        } answers {
            ByteArrayInputStream(byteArrayOf())
        }

        vm.subirDocumento(
            context, token, 1, uri, true
        )

        esperarOperacion()

        assertEquals("El archivo está vacío", vm.error)
    }

    @Test
    fun rechazarDocumentoDemasiadoGrande() = runBlocking {

        every {
            resolver.openInputStream(uri)
        } answers {
            ByteArrayInputStream(
                ByteArray(MAX_DOCUMENTO_BYTES + 1)
            )
        }

        vm.subirDocumento(
            context, token, 1, uri, true
        )

        esperarOperacion()

        assertNotNull(vm.error)
        assertTrue(vm.error!!.contains("5 MB"))

        coVerify(exactly = 0) {
            api.subirDocumento(any(), any(), any())
        }
    }

    @Test
    fun documentoSinNombre() = runBlocking {

        every {
            cursor.moveToFirst()
        } returns false

        vm.subirDocumento(
            context, token, 1, uri, true
        )

        esperarOperacion()

        assertEquals(
            "No se pudo obtener el nombre del archivo",
            vm.error
        )
    }

    @Test
    fun documentoNoDisponible() = runBlocking {

        every {
            resolver.openInputStream(uri)
        } returns null

        vm.subirDocumento(
            context, token, 1, uri, true
        )

        esperarOperacion()

        assertNotNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun abrirDocumentoCorrectamente() = runBlocking {

        vm.abrirDocumento(
            context,
            token,
            1,
            documento
        )

        esperarOperacion()

        assertNull(vm.error)
        assertNotNull(vm.archivoAbierto)

        val archivo = vm.archivoAbierto!!

        assertTrue(archivo.exists())
        assertArrayEquals(contenido, archivo.readBytes())

        vm.consumirArchivo()

        assertNull(vm.archivoAbierto)
    }

    @Test
    fun abrirDocumentoConNombreInvalido() = runBlocking {

        vm.abrirDocumento(
            context,
            token,
            1,
            documento.copy(nombre = "../archivo.txt")
        )

        esperarOperacion()

        assertNotNull(vm.error)
        assertNull(vm.archivoAbierto)
    }

    @Test
    fun descargarDocumentoCorrectamente() = runBlocking {

        val salida = ByteArrayOutputStream()

        every {
            resolver.openOutputStream(uri, "wt")
        } returns salida

        vm.guardarCopia(
            context,
            token,
            1,
            documento,
            uri
        )

        esperarOperacion()

        assertNull(vm.error)

        assertArrayEquals(
            contenido,
            salida.toByteArray()
        )

        assertEquals(
            "Documento descargado correctamente",
            vm.mensaje
        )
    }

    @Test
    fun descargarDocumentoSinDestinoValido() = runBlocking {

        every {
            resolver.openOutputStream(uri, "wt")
        } returns null

        vm.guardarCopia(
            context,
            token,
            1,
            documento,
            uri
        )

        esperarOperacion()

        assertNotNull(vm.error)
    }

    @Test
    fun errorDeDescarga() = runBlocking {

        coEvery {
            api.descargarDocumento(bearer, 1, 1L)
        } throws IOException()

        vm.abrirDocumento(
            context,
            token,
            1,
            documento
        )

        esperarOperacion()

        assertNotNull(vm.error)
        assertNull(vm.archivoAbierto)
        assertFalse(vm.cargando)
    }

    @Test
    fun descargaDemasiadoGrande() = runBlocking {

        coEvery {
            api.descargarDocumento(bearer, 1, 1L)
        } answers {
            ResponseBody.create(
                null,
                ByteArray(MAX_DOCUMENTO_BYTES + 1)
            )
        }

        vm.abrirDocumento(
            context,
            token,
            1,
            documento
        )

        esperarOperacion()

        assertNotNull(vm.error)
        assertTrue(vm.error!!.contains("5 MB"))
        assertNull(vm.archivoAbierto)
    }
}