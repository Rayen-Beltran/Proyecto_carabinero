package com.example.proyectocarabinero.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.example.proyectocarabinero.data.remote.*

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import okhttp3.MediaType
import okhttp3.RequestBody
import okhttp3.MultipartBody


import retrofit2.HttpException
import retrofit2.Response

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.Locale

const val MAX_DOCUMENTO_BYTES = 5 * 1024 * 1024

private val extensionesPermitidas = setOf(
    "pdf",
    "docx",
    "pptx",
    "xlsx",
    "txt",
    "jpg",
    "jpeg",
    "png"
)

fun validarNombreDocumento(nombre: String): String? {

    return when {

        nombre.isBlank() ||
                nombre.length > 180 ||
                nombre.any {
                    it.isISOControl() || it == '/' || it == '\\'
                } ->

            "Nombre de archivo inválido"

        nombre.substringBeforeLast(".", "").isBlank() ->

            "El documento debe tener un nombre y una extensión"

        nombre.substringAfterLast(".", "")
            .lowercase(Locale.ROOT) !in extensionesPermitidas ->

            "Formato de archivo no permitido"

        else -> null
    }
}

fun validarAnuncioMateria(
    titulo: String,
    detalle: String
): String? {

    return when {

        titulo.trim().length !in 3..100 ->

            "El título debe tener entre 3 y 100 caracteres"

        detalle.isBlank() ->

            "Escribe el contenido del anuncio"

        detalle.trim().length > 2000 ->

            "Máximo 2000 caracteres"

        else -> null
    }
}

fun mimeDocumento(nombre: String): String {

    return when (
        nombre.substringAfterLast(".")
            .lowercase(Locale.ROOT)
    ) {

        "pdf" -> "application/pdf"

        "docx" ->
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

        "pptx" ->
            "application/vnd.openxmlformats-officedocument.presentationml.presentation"

        "xlsx" ->
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

        "txt" -> "text/plain"

        "jpg", "jpeg" -> "image/jpeg"

        "png" -> "image/png"

        else -> "application/octet-stream"
    }
}

class MateriasViewModel(
    private val api: MateriasApi = MateriasNet.api
) : ViewModel() {

    var anuncios by mutableStateOf<List<AnuncioMateriaRemoto>>(emptyList())
        private set

    var documentos by mutableStateOf<List<DocumentoMateriaRemoto>>(emptyList())
        private set

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var mensaje by mutableStateOf<String?>(null)
        private set

    var sesionVencida by mutableStateOf(false)
        private set

    var anuncioGuardado by mutableStateOf(false)
        private set

    var archivoAbierto by mutableStateOf<File?>(null)
        private set

    // ==========================
    // CARGAR CONTENIDO
    // ==========================

    fun cargar(
        token: String,
        materiaId: Int
    ) {

        ejecutar {

            anuncios = api.listarAnuncios(
                "Bearer $token",
                materiaId
            )

            documentos = api.listarDocumentos(
                "Bearer $token",
                materiaId
            )
        }
    }

    // ==========================
    // CREAR O EDITAR ANUNCIO
    // ==========================

    fun guardarAnuncio(
        token: String,
        materiaId: Int,
        anuncioId: Long?,
        titulo: String,
        detalle: String,
        autorizado: Boolean
    ) {

        if (!verificarPermiso(autorizado)) return

        val validacion = validarAnuncioMateria(
            titulo,
            detalle
        )

        if (validacion != null) {

            error = validacion
            return
        }

        val request = AnuncioMateriaRequest(
            titulo.trim(),
            detalle.trim()
        )

        ejecutar {

            if (anuncioId == null) {

                api.crearAnuncio(
                    "Bearer $token",
                    materiaId,
                    request
                )

                mensaje = "Anuncio publicado correctamente"

            } else {

                verificarRespuesta(

                    api.editarAnuncio(
                        "Bearer $token",
                        materiaId,
                        anuncioId,
                        request
                    )
                )

                mensaje = "Anuncio actualizado correctamente"
            }

            anuncioGuardado = true

            anuncios = api.listarAnuncios(
                "Bearer $token",
                materiaId
            )
        }
    }

    // ==========================
    // ELIMINAR ANUNCIO
    // ==========================

    fun eliminarAnuncio(
        token: String,
        materiaId: Int,
        anuncioId: Long,
        autorizado: Boolean
    ) {

        if (!verificarPermiso(autorizado)) return

        ejecutar {

            verificarRespuesta(

                api.eliminarAnuncio(
                    "Bearer $token",
                    materiaId,
                    anuncioId
                )
            )

            anuncios = anuncios.filterNot {
                it.id == anuncioId
            }

            mensaje = "Anuncio eliminado correctamente"
        }
    }

    // ==========================
    // SUBIR DOCUMENTO
    // ==========================

    fun subirDocumento(
        context: Context,
        token: String,
        materiaId: Int,
        uri: Uri,
        autorizado: Boolean
    ) {

        if (!verificarPermiso(autorizado)) return

        val appContext = context.applicationContext

        ejecutar {

            val parte = withContext(Dispatchers.IO) {

                val nombre = obtenerNombre(
                    appContext,
                    uri
                )

                validarNombreDocumento(nombre)?.let {
                    throw IllegalArgumentException(it)
                }

                val contenido = appContext.contentResolver
                    .openInputStream(uri)
                    ?.use {
                        leerLimitado(it)
                    }
                    ?: throw IOException(
                        "No se pudo abrir el documento"
                    )

                val body = RequestBody.create(
                    MediaType.parse(mimeDocumento(nombre)),
                    contenido
                )

                MultipartBody.Part.createFormData(
                    "archivo",
                    nombre,
                    body
                )
            }

            api.subirDocumento(
                "Bearer $token",
                materiaId,
                parte
            )

            mensaje = "Documento publicado correctamente"

            documentos = api.listarDocumentos(
                "Bearer $token",
                materiaId
            )
        }
    }

    // ==========================
    // ABRIR DOCUMENTO
    // ==========================

    fun abrirDocumento(
        context: Context,
        token: String,
        materiaId: Int,
        documento: DocumentoMateriaRemoto
    ) {

        val appContext = context.applicationContext

        ejecutar {

            validarNombreDocumento(documento.nombre)?.let {
                throw IllegalArgumentException(it)
            }

            val contenido = descargarBytes(
                token,
                materiaId,
                documento.id
            )

            archivoAbierto = withContext(Dispatchers.IO) {

                val carpeta = File(
                    appContext.cacheDir,
                    "documentos_materia"
                ).apply {
                    mkdirs()
                }

                val extension =
                    documento.nombre.substringAfterLast(".")

                val archivo = File.createTempFile(
                    "documento_",
                    ".$extension",
                    carpeta
                )

                archivo.writeBytes(contenido)

                archivo
            }
        }
    }

    // ==========================
    // GUARDAR COPIA EN DISPOSITIVO
    // ==========================

    fun guardarCopia(
        context: Context,
        token: String,
        materiaId: Int,
        documento: DocumentoMateriaRemoto,
        destino: Uri
    ) {

        val appContext = context.applicationContext

        ejecutar {

            val contenido = descargarBytes(
                token,
                materiaId,
                documento.id
            )

            withContext(Dispatchers.IO) {

                val salida = appContext.contentResolver
                    .openOutputStream(destino, "wt")
                    ?: throw IOException(
                        "No se pudo guardar el documento"
                    )

                salida.use {
                    it.write(contenido)
                }
            }

            mensaje = "Documento descargado correctamente"
        }
    }

    // ==========================
    // ELIMINAR DOCUMENTO
    // ==========================

    fun eliminarDocumento(
        token: String,
        materiaId: Int,
        documentoId: Long,
        autorizado: Boolean
    ) {

        if (!verificarPermiso(autorizado)) return

        ejecutar {

            verificarRespuesta(

                api.eliminarDocumento(
                    "Bearer $token",
                    materiaId,
                    documentoId
                )
            )

            documentos = documentos.filterNot {
                it.id == documentoId
            }

            mensaje = "Documento eliminado correctamente"
        }
    }

    // ==========================
    // DESCARGAR CONTENIDO
    // ==========================

    private suspend fun descargarBytes(
        token: String,
        materiaId: Int,
        documentoId: Long
    ): ByteArray {

        val respuesta = api.descargarDocumento(
            "Bearer $token",
            materiaId,
            documentoId
        )

        return withContext(Dispatchers.IO) {

            respuesta.use {

                if (it.contentLength() > MAX_DOCUMENTO_BYTES) {

                    throw IllegalArgumentException(
                        "El documento supera los 5 MB"
                    )
                }

                leerLimitado(it.byteStream())
            }
        }
    }

    // ==========================
    // OBTENER NOMBRE ORIGINAL
    // ==========================

    private fun obtenerNombre(
        context: Context,
        uri: Uri
    ): String {

        return context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->

            if (cursor.moveToFirst()) {

                val indice = cursor.getColumnIndex(
                    OpenableColumns.DISPLAY_NAME
                )

                if (indice >= 0) {
                    cursor.getString(indice)
                } else {
                    null
                }

            } else {
                null
            }

        } ?: throw IllegalArgumentException(
            "No se pudo obtener el nombre del archivo"
        )
    }

    // ==========================
    // LIMITAR TAMAÑO DE ARCHIVO
    // ==========================

    private fun leerLimitado(
        entrada: InputStream
    ): ByteArray {

        val salida = ByteArrayOutputStream()
        val buffer = ByteArray(8192)

        var total = 0

        while (true) {

            val cantidad = entrada.read(buffer)

            if (cantidad == -1) break

            total += cantidad

            if (total > MAX_DOCUMENTO_BYTES) {

                throw IllegalArgumentException(
                    "El archivo no puede superar los 5 MB"
                )
            }

            salida.write(
                buffer,
                0,
                cantidad
            )
        }

        if (total == 0) {

            throw IllegalArgumentException(
                "El archivo está vacío"
            )
        }

        return salida.toByteArray()
    }

    // ==========================
    // PERMISOS Y RESPUESTAS
    // ==========================

    private fun verificarPermiso(
        autorizado: Boolean
    ): Boolean {

        if (!autorizado) {

            error = "No tienes permisos para gestionar esta materia"
        }

        return autorizado
    }

    private fun verificarRespuesta(
        respuesta: Response<Unit>
    ) {

        if (!respuesta.isSuccessful) {

            throw HttpException(respuesta)
        }
    }

    fun limpiarMensaje() {
        mensaje = null
    }

    fun limpiarError() {
        error = null
    }

    fun limpiarAnuncioGuardado() {
        anuncioGuardado = false
    }

    fun consumirArchivo() {
        archivoAbierto = null
    }

    // ==========================
    // CONTROL DE SOLICITUDES
    // ==========================

    private fun ejecutar(
        accion: suspend () -> Unit
    ) {

        if (cargando || sesionVencida) return

        cargando = true
        error = null
        mensaje = null

        viewModelScope.launch {

            try {

                accion()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                error = when (e) {

                    is HttpException -> when (e.code()) {

                        400 -> "Revisa los datos o el archivo seleccionado"

                        401 -> {

                            anuncios = emptyList()
                            documentos = emptyList()
                            archivoAbierto = null
                            sesionVencida = true

                            "Tu sesión ha vencido"
                        }

                        403 -> "No tienes permisos para esta acción"

                        404 -> "El contenido ya no está disponible"

                        413 -> "El documento supera los 5 MB"

                        429 -> "Demasiadas solicitudes"

                        503 -> "Servidor temporalmente no disponible"

                        else -> "Error del servidor: ${e.code()}"
                    }

                    is IllegalArgumentException ->
                        e.message ?: "Datos inválidos"

                    is IOException ->
                        "No se pudo completar la transferencia del archivo o la conexión"

                    else ->
                        "No se pudo completar la operación"
                }

            } finally {

                cargando = false
            }
        }
    }
}