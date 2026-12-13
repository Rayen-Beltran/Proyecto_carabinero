package com.example.proyectocarabinero.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.proyectocarabinero.data.remote.*
import com.example.proyectocarabinero.viewmodel.*

import java.io.File
import java.util.Locale

// ==========================
// LISTADO DE MATERIAS
// ==========================

@Composable
fun MateriasScreen(
    materiaSeleccionada: MateriaItem?,
    onSeleccionarMateria: (MateriaItem?) -> Unit,
    sesion: MainViewModel
) {

    if (materiaSeleccionada == null) {

        LazyColumn(

            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),

            verticalArrangement =
                Arrangement.spacedBy(12.dp)

        ) {

            itemsIndexed(listaMaterias) { index, materia ->

                MateriaCard(

                    index = index,

                    materia = materia,

                    onClick = {
                        onSeleccionarMateria(materia)
                    }
                )
            }
        }

    } else {

        key(materiaSeleccionada.id) {

            DetalleMateriaScreen(

                materia = materiaSeleccionada,

                sesion = sesion
            )
        }
    }
}

// ==========================
// TARJETA DE MATERIA
// ==========================

@Composable
private fun MateriaCard(
    index: Int,
    materia: MateriaItem,
    onClick: () -> Unit
) {

    var visible by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedVisibility(

        visible = visible,

        enter = fadeIn(
            tween(400, delayMillis = index * 80)
        ) + slideInVertically(
            tween(400, delayMillis = index * 80)
        ) {
            it / 3
        }

    ) {

        Card(

            shape = RoundedCornerShape(16.dp),

            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),

            colors = CardDefaults.cardColors(

                containerColor =
                    MaterialTheme.colorScheme.primaryContainer
            ),

            elevation = CardDefaults.cardElevation(
                defaultElevation = 2.dp
            )

        ) {

            Row(

                modifier = Modifier.padding(16.dp),

                verticalAlignment = Alignment.CenterVertically

            ) {

                Surface(

                    shape = RoundedCornerShape(12.dp),

                    color = MaterialTheme.colorScheme.primary
                        .copy(alpha = 0.15f),

                    modifier = Modifier.size(56.dp)

                ) {

                    Box(
                        contentAlignment = Alignment.Center
                    ) {

                        Icon(

                            Icons.Default.Book,

                            contentDescription = null,

                            modifier = Modifier.size(28.dp),

                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(Modifier.width(16.dp))

                Column(
                    Modifier.weight(1f)
                ) {

                    Text(

                        materia.titulo,

                        style = MaterialTheme.typography.titleMedium,

                        fontWeight = FontWeight.Bold
                    )

                    Text(

                        materia.descripcion,

                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null
                )
            }
        }
    }
}

// ==========================
// DETALLE DE MATERIA
// ==========================

@Composable
private fun DetalleMateriaScreen(
    materia: MateriaItem,
    sesion: MainViewModel
) {

    val context = LocalContext.current

    val token = sesion.tokenActual() ?: return

    val usuarioId = sesion.user?.id ?: return

    if (sesion.requiereCambioPassword) return

    val puedeGestionar =
        sesion.rol?.puedeGestionarMaterias() == true

    val vm: MateriasViewModel = viewModel(
        key = "materia_${usuarioId}_${materia.id}"
    )

    var mostrarDescripcion by remember {
        mutableStateOf(false)
    }

    var mostrarAnuncios by remember {
        mutableStateOf(false)
    }

    var mostrarCuestionarios by remember {
        mutableStateOf(false)
    }

    var mostrarDocumentos by remember {
        mutableStateOf(false)
    }

    var mostrarFormulario by remember {
        mutableStateOf(false)
    }

    var anuncioEditando by remember {
        mutableStateOf<AnuncioMateriaRemoto?>(null)
    }

    var anuncioEliminar by remember {
        mutableStateOf<AnuncioMateriaRemoto?>(null)
    }

    var documentoEliminar by remember {
        mutableStateOf<DocumentoMateriaRemoto?>(null)
    }

    var documentoDescargando by remember {
        mutableStateOf<DocumentoMateriaRemoto?>(null)
    }

    // ==========================
    // SELECTOR NATIVO DE ARCHIVOS
    // ==========================

    val selectorArchivo = rememberLauncherForActivityResult(

        contract = ActivityResultContracts.GetContent()

    ) { uri ->

        uri?.let {

            vm.subirDocumento(

                context = context,

                token = token,

                materiaId = materia.id,

                uri = it,

                autorizado =
                    sesion.rol?.puedeGestionarMaterias() == true
            )
        }
    }

    // ==========================
    // SELECTOR DE DESTINO
    // ==========================

    val guardarArchivo = rememberLauncherForActivityResult(

        contract = ActivityResultContracts.CreateDocument(
            "application/octet-stream"
        )

    ) { uri ->

        val documento = documentoDescargando

        documentoDescargando = null

        if (uri != null && documento != null) {

            vm.guardarCopia(

                context = context,

                token = token,

                materiaId = materia.id,

                documento = documento,

                destino = uri
            )
        }
    }

    // ==========================
    // CARGAR INFORMACIÓN
    // ==========================

    LaunchedEffect(token, materia.id) {

        vm.cargar(
            token,
            materia.id
        )
    }

    LaunchedEffect(vm.sesionVencida) {

        if (vm.sesionVencida) {

            sesion.logout()
        }
    }

    LaunchedEffect(vm.mensaje) {

        vm.mensaje?.let {

            sesion.showMessage(it)

            vm.limpiarMensaje()
        }
    }

    LaunchedEffect(vm.anuncioGuardado) {

        if (vm.anuncioGuardado) {

            mostrarFormulario = false
            anuncioEditando = null

            vm.limpiarAnuncioGuardado()
        }
    }

    LaunchedEffect(vm.archivoAbierto) {

        vm.archivoAbierto?.let { archivo ->

            vm.consumirArchivo()

            abrirDocumentoRemoto(
                context,
                archivo
            )
        }
    }

    // ==========================
    // INTERFAZ PRINCIPAL
    // ==========================

    Column(

        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),

        verticalArrangement = Arrangement.spacedBy(12.dp)

    ) {

        // ENCABEZADO

        Row(

            modifier = Modifier.fillMaxWidth(),

            verticalAlignment = Alignment.CenterVertically

        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(

                    materia.titulo,

                    style = MaterialTheme.typography.headlineSmall,

                    fontWeight = FontWeight.Bold
                )

                Text(

                    materia.descripcion,

                    style = MaterialTheme.typography.bodyMedium
                )
            }

            IconButton(

                enabled = !vm.cargando,

                onClick = {

                    vm.cargar(
                        token,
                        materia.id
                    )
                }

            ) {

                Icon(

                    Icons.Default.Refresh,

                    contentDescription = "Actualizar materia"
                )
            }
        }

        if (vm.cargando) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )

            Text(

                "Procesando solicitud...",

                style = MaterialTheme.typography.bodySmall
            )
        }

        // ERRORES

        vm.error?.let { error ->

            Card(

                colors = CardDefaults.cardColors(

                    containerColor =
                        MaterialTheme.colorScheme.errorContainer
                ),

                modifier = Modifier.fillMaxWidth()

            ) {

                Column(
                    Modifier.padding(12.dp)
                ) {

                    Text(

                        error,

                        color =
                            MaterialTheme.colorScheme.onErrorContainer
                    )

                    TextButton(

                        onClick = {
                            vm.limpiarError()
                        }

                    ) {

                        Text("Cerrar aviso")
                    }
                }
            }
        }

        // ==========================
        // DESCRIPCIÓN
        // ==========================

        SeccionMateria(

            titulo = "Descripción de la asignatura",

            icono = Icons.Default.Info,

            expandido = mostrarDescripcion,

            onClick = {

                mostrarDescripcion = !mostrarDescripcion
            }

        ) {

            Text(materia.descripcion)
        }

        // ==========================
        // ANUNCIOS
        // ==========================

        SeccionMateria(

            titulo =
                "Anuncios de la materia (${vm.anuncios.size})",

            icono = Icons.Default.Campaign,

            expandido = mostrarAnuncios,

            onClick = {

                mostrarAnuncios = !mostrarAnuncios
            }

        ) {

            if (puedeGestionar) {

                OutlinedButton(

                    modifier = Modifier.fillMaxWidth(),

                    enabled = !vm.cargando,

                    onClick = {

                        vm.limpiarError()

                        anuncioEditando = null

                        mostrarFormulario = true
                    }

                ) {

                    Icon(Icons.Default.Add, null)

                    Spacer(Modifier.width(8.dp))

                    Text("Publicar anuncio")
                }
            }

            if (vm.anuncios.isEmpty() && !vm.cargando) {

                Text("No hay anuncios publicados")
            }

            vm.anuncios.forEach { anuncio ->

                Card(

                    modifier = Modifier.fillMaxWidth(),

                    colors = CardDefaults.cardColors(

                        containerColor =
                            MaterialTheme.colorScheme.primaryContainer
                    )

                ) {

                    Column(

                        modifier = Modifier.padding(14.dp),

                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)

                    ) {

                        Text(

                            anuncio.titulo,

                            style =
                                MaterialTheme.typography.titleMedium,

                            fontWeight = FontWeight.Bold
                        )

                        Text(anuncio.detalle)

                        Text(

                            "Publicado por: ${anuncio.autor}",

                            style =
                                MaterialTheme.typography.bodySmall
                        )

                        Text(

                            anuncio.fecha.take(10),

                            style =
                                MaterialTheme.typography.bodySmall
                        )

                        if (puedeGestionar) {

                            HorizontalDivider()

                            Row {

                                TextButton(

                                    enabled = !vm.cargando,

                                    onClick = {

                                        vm.limpiarError()

                                        anuncioEditando = anuncio

                                        mostrarFormulario = true
                                    }

                                ) {

                                    Icon(Icons.Default.Edit, null)

                                    Spacer(Modifier.width(4.dp))

                                    Text("Editar")
                                }

                                TextButton(

                                    enabled = !vm.cargando,

                                    onClick = {

                                        anuncioEliminar = anuncio
                                    }

                                ) {

                                    Icon(

                                        Icons.Default.Delete,

                                        contentDescription = null,

                                        tint =
                                            MaterialTheme.colorScheme.error
                                    )

                                    Spacer(Modifier.width(4.dp))

                                    Text(

                                        "Eliminar",

                                        color =
                                            MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ==========================
        // CUESTIONARIOS
        // ==========================

        SeccionMateria(

            titulo = "Cuestionarios y evaluaciones",

            icono = Icons.Default.Assignment,

            expandido = mostrarCuestionarios,

            onClick = {

                mostrarCuestionarios =
                    !mostrarCuestionarios
            }

        ) {

            CuestionariosRemotosScreen(

                materia = materia,

                sesion = sesion
            )
        }

        // ==========================
        // DOCUMENTOS
        // ==========================

        SeccionMateria(

            titulo =
                "Documentos de estudio (${vm.documentos.size})",

            icono = Icons.Default.Folder,

            expandido = mostrarDocumentos,

            onClick = {

                mostrarDocumentos = !mostrarDocumentos
            }

        ) {

            if (puedeGestionar) {

                OutlinedButton(

                    enabled = !vm.cargando,

                    modifier = Modifier.fillMaxWidth(),

                    onClick = {

                        selectorArchivo.launch("*/*")
                    }

                ) {

                    Icon(Icons.Default.UploadFile, null)

                    Spacer(Modifier.width(8.dp))

                    Text("Subir documento")
                }

                Text(

                    "PDF, Word, PowerPoint, Excel, TXT e imágenes. Máximo 5 MB.",

                    style =
                        MaterialTheme.typography.bodySmall
                )
            }

            if (vm.documentos.isEmpty() && !vm.cargando) {

                Text("No hay documentos disponibles")
            }

            vm.documentos.forEach { documento ->

                Card(

                    modifier = Modifier.fillMaxWidth(),

                    colors = CardDefaults.cardColors(

                        containerColor =
                            MaterialTheme.colorScheme.surfaceVariant
                    )

                ) {

                    Column(

                        modifier = Modifier.padding(14.dp),

                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)

                    ) {

                        Row(

                            verticalAlignment =
                                Alignment.CenterVertically

                        ) {

                            Icon(

                                Icons.Default.Description,

                                contentDescription = null,

                                modifier = Modifier.size(36.dp),

                                tint =
                                    MaterialTheme.colorScheme.primary
                            )

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(

                                    documento.nombre,

                                    fontWeight = FontWeight.Bold
                                )

                                Text(

                                    formatearTamano(
                                        documento.tamanoBytes
                                    ),

                                    style =
                                        MaterialTheme.typography.bodySmall
                                )

                                Text(

                                    "Autor: ${documento.autor}",

                                    style =
                                        MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Row(

                            modifier = Modifier.fillMaxWidth(),

                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)

                        ) {

                            OutlinedButton(

                                modifier = Modifier.weight(1f),

                                enabled = !vm.cargando,

                                onClick = {

                                    vm.abrirDocumento(

                                        context,

                                        token,

                                        materia.id,

                                        documento
                                    )
                                }

                            ) {

                                Text("Abrir")
                            }

                            Button(

                                modifier = Modifier.weight(1f),

                                enabled = !vm.cargando,

                                onClick = {

                                    documentoDescargando =
                                        documento

                                    guardarArchivo.launch(
                                        documento.nombre
                                    )
                                }

                            ) {

                                Text("Descargar")
                            }
                        }

                        if (puedeGestionar) {

                            TextButton(

                                enabled = !vm.cargando,

                                onClick = {

                                    documentoEliminar = documento
                                }

                            ) {

                                Icon(

                                    Icons.Default.Delete,

                                    contentDescription = null,

                                    tint =
                                        MaterialTheme.colorScheme.error
                                )

                                Spacer(Modifier.width(4.dp))

                                Text(

                                    "Eliminar documento",

                                    color =
                                        MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ==========================
    // FORMULARIO DE ANUNCIO
    // ==========================

    if (mostrarFormulario && puedeGestionar) {

        AnuncioMateriaDialog(

            anuncio = anuncioEditando,

            cargando = vm.cargando,

            errorServidor = vm.error,

            onCerrar = {

                mostrarFormulario = false

                anuncioEditando = null

                vm.limpiarError()
            },

            onGuardar = { titulo, detalle ->

                vm.guardarAnuncio(

                    token = token,

                    materiaId = materia.id,

                    anuncioId = anuncioEditando?.id,

                    titulo = titulo,

                    detalle = detalle,

                    autorizado =
                        sesion.rol?.puedeGestionarMaterias() == true
                )
            }
        )
    }

    // ==========================
    // CONFIRMAR ELIMINAR ANUNCIO
    // ==========================

    if (puedeGestionar) {

        anuncioEliminar?.let { anuncio ->

            ConfirmarEliminarContenido(

                titulo = "Eliminar anuncio",

                detalle =
                    "¿Quieres eliminar \"${anuncio.titulo}\"?",

                onCancelar = {

                    anuncioEliminar = null
                },

                onConfirmar = {

                    vm.eliminarAnuncio(

                        token,

                        materia.id,

                        anuncio.id,

                        sesion.rol?.puedeGestionarMaterias() == true
                    )

                    anuncioEliminar = null
                }
            )
        }

        // CONFIRMAR ELIMINAR DOCUMENTO

        documentoEliminar?.let { documento ->

            ConfirmarEliminarContenido(

                titulo = "Eliminar documento",

                detalle =
                    "¿Quieres eliminar \"${documento.nombre}\"? " +
                            "Dejará de estar disponible para todos los usuarios.",

                onCancelar = {

                    documentoEliminar = null
                },

                onConfirmar = {

                    vm.eliminarDocumento(

                        token,

                        materia.id,

                        documento.id,

                        sesion.rol?.puedeGestionarMaterias() == true
                    )

                    documentoEliminar = null
                }
            )
        }
    }
}

// ==========================
// SECCIÓN EXPANDIBLE
// ==========================

@Composable
private fun SeccionMateria(
    titulo: String,
    icono: ImageVector,
    expandido: Boolean,
    onClick: () -> Unit,
    contenido: @Composable ColumnScope.() -> Unit
) {

    Card(

        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(12.dp),

        colors = CardDefaults.cardColors(

            containerColor =
                MaterialTheme.colorScheme.surface
        ),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )

    ) {

        Column {

            Row(

                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(16.dp),

                verticalAlignment = Alignment.CenterVertically

            ) {

                Icon(

                    icono,

                    contentDescription = null,

                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.width(12.dp))

                Text(

                    titulo,

                    modifier = Modifier.weight(1f),

                    fontWeight = FontWeight.Bold
                )

                Icon(

                    if (expandido)
                        Icons.Default.ExpandLess
                    else
                        Icons.Default.ExpandMore,

                    contentDescription = null
                )
            }

            AnimatedVisibility(
                visible = expandido
            ) {

                Column(

                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),

                    verticalArrangement =
                        Arrangement.spacedBy(10.dp),

                    content = contenido
                )
            }
        }
    }
}

// ==========================
// FORMULARIO ANUNCIO
// ==========================

@Composable
private fun AnuncioMateriaDialog(
    anuncio: AnuncioMateriaRemoto?,
    cargando: Boolean,
    errorServidor: String?,
    onCerrar: () -> Unit,
    onGuardar: (String, String) -> Unit
) {

    var titulo by remember(anuncio?.id) {

        mutableStateOf(anuncio?.titulo ?: "")
    }

    var detalle by remember(anuncio?.id) {

        mutableStateOf(anuncio?.detalle ?: "")
    }

    var enviado by remember {
        mutableStateOf(false)
    }

    val errorTitulo =
        titulo.trim().length !in 3..100

    val errorDetalle =
        detalle.isBlank() ||
                detalle.trim().length > 2000

    AlertDialog(

        onDismissRequest = {

            if (!cargando) onCerrar()
        },

        title = {

            Text(

                if (anuncio == null)
                    "Publicar anuncio"
                else
                    "Editar anuncio"
            )
        },

        text = {

            Column(

                verticalArrangement =
                    Arrangement.spacedBy(10.dp)

            ) {

                OutlinedTextField(

                    value = titulo,

                    onValueChange = {
                        titulo = it
                    },

                    label = {
                        Text("Título")
                    },

                    leadingIcon = {
                        Icon(Icons.Default.Title, null)
                    },

                    isError = enviado && errorTitulo,

                    supportingText = {

                        Text(

                            if (enviado && errorTitulo)
                                "Entre 3 y 100 caracteres"
                            else
                                "${titulo.length}/100"
                        )
                    },

                    enabled = !cargando,

                    singleLine = true,

                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(

                    value = detalle,

                    onValueChange = {
                        detalle = it
                    },

                    label = {
                        Text("Contenido")
                    },

                    leadingIcon = {
                        Icon(Icons.Default.Description, null)
                    },

                    isError = enviado && errorDetalle,

                    supportingText = {

                        Text(

                            if (enviado && errorDetalle)
                                "Contenido obligatorio, máximo 2000 caracteres"
                            else
                                "${detalle.length}/2000"
                        )
                    },

                    minLines = 3,

                    maxLines = 6,

                    enabled = !cargando,

                    modifier = Modifier.fillMaxWidth()
                )

                errorServidor?.let {

                    Text(

                        it,

                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (cargando) {

                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },

        confirmButton = {

            Button(

                enabled = !cargando,

                onClick = {

                    enviado = true

                    if (!errorTitulo && !errorDetalle) {

                        onGuardar(
                            titulo.trim(),
                            detalle.trim()
                        )
                    }
                }

            ) {

                Text(

                    if (cargando)
                        "Guardando..."
                    else
                        "Guardar"
                )
            }
        },

        dismissButton = {

            TextButton(

                enabled = !cargando,

                onClick = onCerrar

            ) {

                Text("Cancelar")
            }
        }
    )
}

// ==========================
// CONFIRMAR ELIMINACIÓN
// ==========================

@Composable
private fun ConfirmarEliminarContenido(
    titulo: String,
    detalle: String,
    onCancelar: () -> Unit,
    onConfirmar: () -> Unit
) {

    AlertDialog(

        onDismissRequest = onCancelar,

        icon = {

            Icon(

                Icons.Default.Delete,

                contentDescription = null,

                tint = MaterialTheme.colorScheme.error
            )
        },

        title = {
            Text(titulo)
        },

        text = {
            Text(detalle)
        },

        confirmButton = {

            TextButton(
                onClick = onConfirmar
            ) {

                Text(

                    "Eliminar",

                    color = MaterialTheme.colorScheme.error
                )
            }
        },

        dismissButton = {

            TextButton(
                onClick = onCancelar
            ) {

                Text("Cancelar")
            }
        }
    )
}

// ==========================
// MOSTRAR TAMAÑO
// ==========================

private fun formatearTamano(
    bytes: Long
): String {

    return when {

        bytes >= 1024 * 1024 ->

            String.format(
                Locale.getDefault(),
                "%.2f MB",
                bytes / (1024.0 * 1024.0)
            )

        bytes >= 1024 ->

            String.format(
                Locale.getDefault(),
                "%.1f KB",
                bytes / 1024.0
            )

        else -> "$bytes bytes"
    }
}

// ==========================
// ABRIR DOCUMENTO DESCARGADO
// ==========================

private fun abrirDocumentoRemoto(
    context: Context,
    archivo: File
) {

    try {

        val uri = FileProvider.getUriForFile(

            context,

            "${context.packageName}.fileprovider",

            archivo
        )

        val intent = Intent(Intent.ACTION_VIEW).apply {

            setDataAndType(

                uri,

                mimeDocumento(archivo.name)
            )

            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        context.startActivity(

            Intent.createChooser(
                intent,
                "Abrir documento con"
            )
        )

    } catch (e: Exception) {

        Toast.makeText(

            context,

            "No se encontró una aplicación compatible con este documento",

            Toast.LENGTH_LONG

        ).show()
    }
}