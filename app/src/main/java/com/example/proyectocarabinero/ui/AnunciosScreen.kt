package com.example.proyectocarabinero.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import androidx.lifecycle.viewmodel.compose.viewModel

import com.example.proyectocarabinero.data.remote.Anuncio
import com.example.proyectocarabinero.viewmodel.AnunciosViewModel
import com.example.proyectocarabinero.viewmodel.MainViewModel

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

// ==========================
// PANTALLA DE ANUNCIOS
// ==========================

@Composable
fun AnunciosScreen(
    sesion: MainViewModel,
    vm: AnunciosViewModel = viewModel()
) {

    val token = sesion.tokenActual()

    if (
        token == null ||
        sesion.user == null ||
        sesion.requiereCambioPassword
    ) {

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {

            Text("Debes iniciar sesión")
        }

        return
    }

    val puedeGestionar =
        sesion.puedeGestionarAnuncios()

    var editando by remember {
        mutableStateOf<Anuncio?>(null)
    }

    var mostrarForm by remember {
        mutableStateOf(false)
    }

    var confirmarEliminar by remember {
        mutableStateOf<Anuncio?>(null)
    }

    // CARGAR ANUNCIOS

    LaunchedEffect(token) {

        vm.cargar(token)
    }

    // CONTROLAR SESIÓN

    LaunchedEffect(vm.sesionVencida) {

        if (vm.sesionVencida) {

            sesion.logout()
        }
    }

    // MOSTRAR MENSAJES

    LaunchedEffect(vm.mensaje) {

        vm.mensaje?.let {

            sesion.showMessage(it)

            vm.limpiarMensaje()
        }
    }

    Scaffold(

        floatingActionButton = {

            // SOLO PROFESORES Y ADMINISTRADOR

            if (puedeGestionar && !vm.cargando) {

                FloatingActionButton(

                    onClick = {

                        editando = null
                        mostrarForm = true
                    }

                ) {

                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Nuevo anuncio"
                    )
                }
            }
        }

    ) { pad ->

        Column(

            modifier = Modifier
                .padding(pad)
                .fillMaxSize()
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

                        text = "Anuncios institucionales",

                        style = MaterialTheme.typography.titleLarge,

                        fontWeight = FontWeight.Bold
                    )

                    Text(

                        text = if (puedeGestionar) {

                            "Consulta y administra los anuncios"

                        } else {

                            "Consulta los avisos de la institución"
                        },

                        style = MaterialTheme.typography.bodySmall
                    )
                }

                IconButton(

                    onClick = {

                        vm.cargar(token)
                    },

                    enabled = !vm.cargando

                ) {

                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Actualizar anuncios"
                    )
                }
            }

            if (vm.cargando) {

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // MENSAJES DE ERROR

            vm.error?.let { error ->

                Card(

                    colors = CardDefaults.cardColors(

                        containerColor =
                            MaterialTheme.colorScheme.errorContainer
                    ),

                    modifier = Modifier.fillMaxWidth()

                ) {

                    Column(
                        Modifier.padding(16.dp)
                    ) {

                        Text(

                            text = error,

                            color =
                                MaterialTheme.colorScheme.onErrorContainer
                        )

                        TextButton(

                            onClick = {

                                vm.cargar(token)
                            },

                            enabled = !vm.cargando

                        ) {

                            Text("Actualizar lista")
                        }
                    }
                }
            }

            // LISTA VACÍA

            if (
                vm.anuncios.isEmpty() &&
                !vm.cargando &&
                vm.error == null
            ) {

                Box(

                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),

                    contentAlignment = Alignment.Center

                ) {

                    Column(

                        horizontalAlignment =
                            Alignment.CenterHorizontally,

                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)

                    ) {

                        Icon(

                            Icons.Default.Campaign,

                            contentDescription = null,

                            modifier = Modifier.size(64.dp),

                            tint = MaterialTheme.colorScheme.primary
                        )

                        Text("No hay anuncios disponibles")
                    }
                }

            } else {

                // LISTADO DE ANUNCIOS

                LazyColumn(

                    modifier = Modifier.weight(1f),

                    contentPadding = PaddingValues(
                        bottom = if (puedeGestionar) 88.dp else 16.dp
                    ),

                    verticalArrangement = Arrangement.spacedBy(12.dp)

                ) {

                    items(

                        items = vm.anuncios.sortedByDescending {
                            it.id
                        },

                        key = { it.id ?: 0L }

                    ) { anuncio ->

                        Card(

                            modifier = Modifier.fillMaxWidth(),

                            colors = CardDefaults.cardColors(

                                containerColor =
                                    MaterialTheme.colorScheme.primaryContainer
                            ),

                            elevation = CardDefaults.cardElevation(
                                defaultElevation = 2.dp
                            )

                        ) {

                            Column(

                                modifier = Modifier.padding(16.dp),

                                verticalArrangement =
                                    Arrangement.spacedBy(8.dp)

                            ) {

                                Row(

                                    verticalAlignment =
                                        Alignment.CenterVertically

                                ) {

                                    Icon(
                                        Icons.Default.Campaign,
                                        contentDescription = null
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Text(

                                        text = anuncio.titulo,

                                        style =
                                            MaterialTheme.typography.titleMedium,

                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(anuncio.contenido)

                                anuncio.fecha?.let {

                                    Text(

                                        text = "Publicado: $it",

                                        style =
                                            MaterialTheme.typography.bodySmall,

                                        color =
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // PERMISOS DE EDICIÓN

                                if (puedeGestionar) {

                                    HorizontalDivider()

                                    Row(

                                        horizontalArrangement =
                                            Arrangement.spacedBy(8.dp)

                                    ) {

                                        TextButton(

                                            onClick = {

                                                editando = anuncio
                                                mostrarForm = true
                                            },

                                            enabled = !vm.cargando

                                        ) {

                                            Icon(
                                                Icons.Default.Edit,
                                                null
                                            )

                                            Spacer(Modifier.width(4.dp))

                                            Text("Editar")
                                        }

                                        TextButton(

                                            onClick = {

                                                confirmarEliminar = anuncio
                                            },

                                            enabled =
                                                !vm.cargando && anuncio.id != null

                                        ) {

                                            Icon(

                                                Icons.Default.Delete,

                                                contentDescription = null,

                                                tint =
                                                    MaterialTheme.colorScheme.error
                                            )

                                            Spacer(Modifier.width(4.dp))

                                            Text(

                                                text = "Eliminar",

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
            }
        }
    }

    // ==========================
    // FORMULARIO DE ANUNCIO
    // ==========================

    if (mostrarForm && puedeGestionar) {

        AnuncioDialog(

            anuncio = editando,

            onCancel = {

                mostrarForm = false
            },

            onSave = {

                vm.guardar(
                    token = token,
                    anuncio = it,
                    autorizado = sesion.puedeGestionarAnuncios()
                )

                mostrarForm = false
            }
        )
    }

    // ==========================
    // CONFIRMAR ELIMINACIÓN
    // ==========================

    if (puedeGestionar) {

        confirmarEliminar?.let { anuncio ->

            AlertDialog(

                onDismissRequest = {

                    confirmarEliminar = null
                },

                icon = {

                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null
                    )
                },

                title = {

                    Text("Eliminar anuncio")
                },

                text = {

                    Text(
                        "¿Seguro que quieres eliminar el anuncio " +
                                "\"${anuncio.titulo}\"?"
                    )
                },

                confirmButton = {

                    TextButton(

                        onClick = {

                            anuncio.id?.let { id ->

                                vm.eliminar(
                                    token = token,
                                    id = id,
                                    autorizado = sesion.puedeGestionarAnuncios()
                                )
                            }

                            confirmarEliminar = null
                        },

                        enabled = !vm.cargando

                    ) {

                        Text(

                            text = "Eliminar",

                            color =
                                MaterialTheme.colorScheme.error
                        )
                    }
                },

                dismissButton = {

                    TextButton(

                        onClick = {

                            confirmarEliminar = null
                        }

                    ) {

                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

// ==========================
// VALIDACIONES
// ==========================

fun validarTituloAnuncio(titulo: String): String? {

    return when {

        titulo.trim().length < 3 ->
            "Mínimo 3 caracteres"

        titulo.trim().length > 100 ->
            "Máximo 100 caracteres"

        else -> null
    }
}

fun validarContenidoAnuncio(contenido: String): String? {

    return when {

        contenido.isBlank() ->
            "Escribe el contenido"

        contenido.trim().length > 1000 ->
            "Máximo 1000 caracteres"

        else -> null
    }
}

// ==========================
// CREAR Y EDITAR ANUNCIOS
// ==========================

@Composable
fun AnuncioDialog(
    anuncio: Anuncio?,
    onCancel: () -> Unit,
    onSave: (Anuncio) -> Unit
) {

    var titulo by remember {

        mutableStateOf(anuncio?.titulo ?: "")
    }

    var contenido by remember {

        mutableStateOf(anuncio?.contenido ?: "")
    }

    var enviado by remember {

        mutableStateOf(false)
    }

    val tErr = validarTituloAnuncio(titulo)

    val cErr = validarContenidoAnuncio(contenido)

    AlertDialog(

        onDismissRequest = onCancel,

        title = {

            Text(

                if (anuncio == null) {

                    "Nuevo anuncio"

                } else {

                    "Editar anuncio"
                }
            )
        },

        text = {

            Column(

                verticalArrangement = Arrangement.spacedBy(8.dp)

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

                    isError = enviado && tErr != null,

                    supportingText = {

                        Text(
                            if (enviado && tErr != null) {

                                tErr

                            } else {

                                "${titulo.length}/100"
                            }
                        )
                    },

                    modifier = Modifier.fillMaxWidth(),

                    singleLine = true
                )

                OutlinedTextField(

                    value = contenido,

                    onValueChange = {
                        contenido = it
                    },

                    label = {
                        Text("Contenido")
                    },

                    leadingIcon = {
                        Icon(Icons.Default.Description, null)
                    },

                    isError = enviado && cErr != null,

                    supportingText = {

                        Text(

                            if (enviado && cErr != null) {

                                cErr

                            } else {

                                "${contenido.length}/1000"
                            }
                        )
                    },

                    modifier = Modifier.fillMaxWidth(),

                    minLines = 3,

                    maxLines = 6
                )
            }
        },

        confirmButton = {

            TextButton(

                onClick = {

                    enviado = true

                    if (tErr == null && cErr == null) {

                        onSave(

                            Anuncio(

                                id = anuncio?.id,

                                titulo = titulo.trim(),

                                contenido = contenido.trim(),

                                fecha = anuncio?.fecha
                            )
                        )
                    }
                }

            ) {

                Text("Guardar")
            }
        },

        dismissButton = {

            TextButton(onClick = onCancel) {

                Text("Cancelar")
            }
        }
    )
}

// ==========================
// MODELOS DE MATERIAS
// ==========================

data class MateriaItem(
    val id: Int,
    val titulo: String,
    val descripcion: String
)

data class PreguntaItem(
    val enunciado: String,
    val opciones: List<String>,
    val correctaIndex: Int,
    val puntos: Int
)

data class CuestionarioItem(
    val id: Long,
    val titulo: String,
    val preguntas: List<PreguntaItem>,
    val ultimoPuntaje: Int? = null,
    val puntajeMaximo: Int = preguntas.sumOf { it.puntos }
)

data class AnuncioMateriaItem(
    val id: Long,
    val titulo: String,
    val detalle: String
)

val listaMaterias = listOf(

    MateriaItem(
        1,
        "Materia 1",
        "Derecho Policial y Normativa General"
    ),

    MateriaItem(
        2,
        "Materia 2",
        "Procedimientos Operativos Policiales"
    ),

    MateriaItem(
        3,
        "Materia 3",
        "Criminalística y Manejo de Evidencia"
    ),

    MateriaItem(
        4,
        "Materia 4",
        "Derechos Humanos Aplicados a la Función Policial"
    ),

    MateriaItem(
        5,
        "Materia 5",
        "Primeros Auxilios y Gestión de Emergencias"
    )
)

// ==========================
// CALCULAR PUNTAJE
// ==========================

fun calcularPuntajeCuestionario(
    preguntas: List<PreguntaItem>,
    respuestas: Map<Int, Int>
): Int {

    var total = 0

    preguntas.forEachIndexed { idx, preg ->

        if (respuestas[idx] == preg.correctaIndex) {

            total += preg.puntos
        }
    }

    return total
}

// ==========================
// GUARDAR ANUNCIOS DE MATERIA
// ==========================

fun guardarAnunciosMateria(
    carpeta: File,
    lista: List<AnuncioMateriaItem>
) {

    val arr = JSONArray()

    lista.forEach {

        arr.put(JSONObject().apply {

            put("id", it.id)
            put("titulo", it.titulo)
            put("detalle", it.detalle)
        })
    }

    File(
        carpeta,
        "anuncios_materia.json"
    ).writeText(arr.toString())
}

// ==========================
// CARGAR ANUNCIOS DE MATERIA
// ==========================

fun cargarAnunciosMateria(
    carpeta: File
): List<AnuncioMateriaItem> {

    val f = File(
        carpeta,
        "anuncios_materia.json"
    )

    if (!f.exists()) return emptyList()

    return try {

        val arr = JSONArray(f.readText())

        (0 until arr.length()).map { i ->

            val obj = arr.getJSONObject(i)

            AnuncioMateriaItem(

                id = obj.getLong("id"),

                titulo = obj.getString("titulo"),

                detalle = obj.getString("detalle")
            )
        }

    } catch (_: Exception) {

        emptyList()
    }
}

// ==========================
// GUARDAR CUESTIONARIOS
// ==========================

fun guardarCuestionariosMateria(
    carpeta: File,
    lista: List<CuestionarioItem>
) {

    val arr = JSONArray()

    lista.forEach { q ->

        val pregArr = JSONArray()

        q.preguntas.forEach { p ->

            pregArr.put(JSONObject().apply {

                put("enunciado", p.enunciado)

                put("opciones", JSONArray(p.opciones))

                put("correctaIndex", p.correctaIndex)

                put("puntos", p.puntos)
            })
        }

        arr.put(JSONObject().apply {

            put("id", q.id)

            put("titulo", q.titulo)

            put("preguntas", pregArr)

            if (q.ultimoPuntaje != null) {

                put("ultimoPuntaje", q.ultimoPuntaje)
            }
        })
    }

    File(
        carpeta,
        "cuestionarios_materia.json"
    ).writeText(arr.toString())
}

// ==========================
// CARGAR CUESTIONARIOS
// ==========================

fun cargarCuestionariosMateria(
    carpeta: File
): List<CuestionarioItem> {

    val f = File(
        carpeta,
        "cuestionarios_materia.json"
    )

    if (!f.exists()) return emptyList()

    return try {

        val arr = JSONArray(f.readText())

        (0 until arr.length()).map { i ->

            val obj = arr.getJSONObject(i)

            val pregArr = obj.getJSONArray("preguntas")

            val preguntas = (0 until pregArr.length()).map { j ->

                val pObj = pregArr.getJSONObject(j)

                val opsArr = pObj.getJSONArray("opciones")

                val ops = (0 until opsArr.length()).map { k ->

                    opsArr.getString(k)
                }

                PreguntaItem(

                    enunciado = pObj.getString("enunciado"),

                    opciones = ops,

                    correctaIndex = pObj.getInt("correctaIndex"),

                    puntos = pObj.getInt("puntos")
                )
            }

            CuestionarioItem(

                id = obj.getLong("id"),

                titulo = obj.getString("titulo"),

                preguntas = preguntas,

                ultimoPuntaje = if (obj.has("ultimoPuntaje")) {

                    obj.getInt("ultimoPuntaje")

                } else {

                    null
                }
            )
        }

    } catch (_: Exception) {

        emptyList()
    }
}