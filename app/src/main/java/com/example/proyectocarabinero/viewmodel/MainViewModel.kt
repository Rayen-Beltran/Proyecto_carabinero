package com.example.proyectocarabinero.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.FileProvider

import com.example.proyectocarabinero.data.AppDb
import com.example.proyectocarabinero.data.Doc
import com.example.proyectocarabinero.data.User
import com.example.proyectocarabinero.data.RolUsuario
import com.example.proyectocarabinero.data.UsuariosRepository
import com.example.proyectocarabinero.data.remote.LoginResponse

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

import retrofit2.HttpException
import java.io.IOException
import java.io.File

class MainViewModel(
    private val app: Application
) : AndroidViewModel(app) {

    companion object {

        val ALLOWED_MIME = listOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    }

    private val db = AppDb(app)
    private val repository = UsuariosRepository()

    private var authJob: Job? = null

    // ==========================
    // SESIÓN REMOTA
    // ==========================

    private var token: String? = null

    var user by mutableStateOf<User?>(null)
        private set

    var rol by mutableStateOf<RolUsuario?>(null)
        private set

    var requiereCambioPassword by mutableStateOf(false)
        private set

    var cargandoAuth by mutableStateOf(false)
        private set

    var errorAuth by mutableStateOf<String?>(null)
        private set

    var documents by mutableStateOf<List<Doc>>(emptyList())
        private set

    var message by mutableStateOf<String?>(null)
        private set

    init {
        // Eliminar la antigua sesión de SQLite.
        app.getSharedPreferences(
            "session",
            Context.MODE_PRIVATE
        ).edit().remove("user_id").apply()
    }

    // ==========================
    // INICIO DE SESIÓN
    // ==========================

    fun iniciarSesion(
        correo: String,
        password: String
    ) {

        if (cargandoAuth) return

        cargandoAuth = true
        errorAuth = null

        authJob = viewModelScope.launch {

            try {

                val respuesta = repository.login(
                    correo,
                    password
                )

                guardarSesion(respuesta)

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                errorAuth = obtenerError(e)

            } finally {

                cargandoAuth = false
            }
        }
    }

    // ==========================
    // CAMBIO DE CONTRASEÑA
    // ==========================

    fun cambiarPasswordInicial(
        actual: String,
        nueva: String
    ) {

        val tokenActual = token ?: return

        if (cargandoAuth) return

        cargandoAuth = true
        errorAuth = null

        authJob = viewModelScope.launch {

            try {

                val respuesta = repository.cambiarPassword(
                    tokenActual,
                    actual,
                    nueva
                )

                guardarSesion(respuesta)

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                errorAuth = obtenerError(e)

            } finally {

                cargandoAuth = false
            }
        }
    }

    private fun guardarSesion(
        respuesta: LoginResponse
    ) {

        val rolRecibido = RolUsuario.valueOf(
            respuesta.rol
        )

        require(respuesta.id > 0)
        require(respuesta.token.isNotBlank())

        val nombreCompleto = listOfNotNull(
            respuesta.nombre,
            respuesta.apellido
        ).filter { it.isNotBlank() }
            .joinToString(" ")

        token = respuesta.token

        rol = rolRecibido

        requiereCambioPassword =
            respuesta.cambiarPassword

        user = User(
            id = respuesta.id,
            name = nombreCompleto,
            email = respuesta.correo
        )

        if (!requiereCambioPassword) {
            loadDocs()
        } else {
            documents = emptyList()
        }
    }

    private fun obtenerError(e: Exception): String {

        return when (e) {

            is HttpException -> when (e.code()) {

                400 -> "Revisa los datos ingresados"

                401 -> "Correo, contraseña o sesión incorrectos"

                403 -> "No tienes autorización para realizar esta acción"

                429 -> "Demasiados intentos. Intenta más tarde"

                500 -> "Error interno del servidor"

                503 -> "El servidor no está disponible"

                else -> "Error de conexión: ${e.code()}"
            }

            is IOException ->
                "No se pudo conectar con Render"

            else ->
                "No se pudo completar la operación"
        }
    }

    fun limpiarErrorAuth() {
        errorAuth = null
    }

    fun tokenActual(): String? = token

    // ==========================
    // PERMISOS
    // ==========================

    fun puedeGestionarAnuncios(): Boolean =
        !requiereCambioPassword &&
                rol?.puedeGestionarAnuncios() == true

    fun puedeGestionarCuestionarios(): Boolean =
        !requiereCambioPassword &&
                rol?.puedeGestionarCuestionarios() == true

    fun puedeResolverCuestionarios(): Boolean =
        !requiereCambioPassword &&
                rol?.puedeResolverCuestionarios() == true

    fun puedeGestionarUsuarios(): Boolean =
        !requiereCambioPassword &&
                rol?.puedeGestionarUsuarios() == true

    // ==========================
    // CERRAR SESIÓN
    // ==========================

    fun logout() {

        authJob?.cancel()

        token = null
        user = null
        rol = null

        requiereCambioPassword = false
        cargandoAuth = false
        errorAuth = null

        documents = emptyList()
        message = null
    }

    // ==========================
    // MENSAJES
    // ==========================

    fun showMessage(m: String) {
        message = m
    }

    fun consumeMessage() {
        message = null
    }

    // ==========================
    // ALMACENAMIENTO LOCAL
    // ==========================

    private fun loadDocs() {

        documents = user?.let {
            db.docs(-it.id)
        } ?: emptyList()
    }

    // ==========================
    // FOTO DE PERFIL
    // ==========================

    var photoVersion by mutableStateOf(0)
        private set

    private fun avatarFile() =
        File(
            app.filesDir,
            "avatars/remote_${user?.id ?: 0}.jpg"
        ).also {
            it.parentFile?.mkdirs()
        }

    private fun tempFile() =
        File(
            app.filesDir,
            "avatars/tmp.jpg"
        ).also {
            it.parentFile?.mkdirs()
        }

    fun newPhotoUri(): Uri =
        FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            tempFile()
        )

    fun onPhotoTaken(ok: Boolean) {

        if (!ok || user == null) return

        tempFile().copyTo(
            avatarFile(),
            overwrite = true
        )

        tempFile().delete()

        photoVersion++

        message = "Foto de perfil actualizada"
    }

    fun setPhotoFromGallery(uri: Uri) {

        if (user == null) return

        try {

            app.contentResolver.openInputStream(uri)
                ?.use { input ->

                    avatarFile().outputStream().use {
                        input.copyTo(it)
                    }

                } ?: throw IOException()

            photoVersion++

            message = "Foto de perfil actualizada"

        } catch (e: Exception) {

            message = "No se pudo cargar la imagen"
        }
    }

    fun hasPhoto() = avatarFile().exists()

    fun removePhoto() {

        avatarFile().delete()

        photoVersion++

        message = "Foto eliminada"
    }

    fun loadPhoto(): Bitmap? {

        val f = avatarFile()

        if (!f.exists()) return null

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        BitmapFactory.decodeFile(
            f.path,
            bounds
        )

        var sample = 1

        while (bounds.outWidth / sample > 600) {
            sample *= 2
        }

        val bmp = BitmapFactory.decodeFile(
            f.path,
            BitmapFactory.Options().apply {
                inSampleSize = sample
            }
        ) ?: return null

        val degrees = when (

            ExifInterface(f.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )

        ) {

            ExifInterface.ORIENTATION_ROTATE_90 -> 90f

            ExifInterface.ORIENTATION_ROTATE_180 -> 180f

            ExifInterface.ORIENTATION_ROTATE_270 -> 270f

            else -> 0f
        }

        if (degrees == 0f) return bmp

        val matrix = Matrix().apply {
            postRotate(degrees)
        }

        return Bitmap.createBitmap(
            bmp,
            0,
            0,
            bmp.width,
            bmp.height,
            matrix,
            true
        )
    }

    // ==========================
    // DOCUMENTOS
    // ==========================

    fun addDocument(uri: Uri) {

        val u = user ?: return

        if (requiereCambioPassword) return

        val resolver = app.contentResolver

        val mime = resolver.getType(uri)

        if (mime == null || mime !in ALLOWED_MIME) {

            message =
                "Solo se permiten archivos PDF o Word"

            return
        }

        var name = "documento"

        var size = 0L

        resolver.query(
            uri,
            null,
            null,
            null,
            null
        )?.use { c ->

            if (c.moveToFirst()) {

                val n = c.getColumnIndex(
                    OpenableColumns.DISPLAY_NAME
                )

                val s = c.getColumnIndex(
                    OpenableColumns.SIZE
                )

                if (n >= 0) {
                    name = c.getString(n)
                }

                if (s >= 0 && !c.isNull(s)) {
                    size = c.getLong(s)
                }
            }
        }

        try {

            resolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

        } catch (_: Exception) {
        }

        db.addDoc(
            -u.id,
            name,
            uri.toString(),
            mime,
            size
        )

        loadDocs()

        message = "Documento cargado"
    }

    fun deleteDocument(doc: Doc) {

        if (documents.none { it.id == doc.id }) return

        try {

            app.contentResolver
                .releasePersistableUriPermission(
                    Uri.parse(doc.uri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )

        } catch (_: Exception) {
        }

        db.deleteDoc(doc.id)

        loadDocs()

        message = "Documento eliminado"
    }

    fun closeDb() {
        db.close()
    }

    override fun onCleared() {

        db.close()

        super.onCleared()
    }
}